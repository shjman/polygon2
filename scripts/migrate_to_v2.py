#!/usr/bin/env python3
"""Копирует расходы и категории из старых коллекций в spendings_v2 и categories_v2 с теми же id и сверяет их.
Без аргументов только сверка. С --write создаёт недостающие документы: существующие в v2 не перезаписываются,
ничего не удаляется, старые коллекции не меняются.
ВНИМАНИЕ: повторный --write вернёт расходы, удалённые уже в v2, — сначала смотреть сверку."""
import collections, datetime, json, re, subprocess, sys, urllib.error, urllib.parse, urllib.request

TARGET = "spendings-dev"  # боевой проект подставляется только при согласованном переезде, см. CLAUDE.md
ROOT = f"projects/{TARGET}/databases/(default)/documents"
API = "https://firestore.googleapis.com/v1/"
UNKNOWN_CATEGORY_ID = "id of the empty category"
SPENDING_FIELDS = {"uuid", "date", "spentAmount", "categoryID", "note", "category"}
CATEGORY_FIELDS = {"id", "name"}
TOKEN = None


def call(url, body=None):
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(url, data=data, headers={"Authorization": f"Bearer {TOKEN}", "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=60) as resp:
            return json.load(resp)
    except urllib.error.HTTPError as e:
        raise SystemExit(f"HTTP {e.code}: {e.read().decode()[:600]}")


def documents(path, show_missing=False):
    result, token = [], None
    while True:
        query = {"pageSize": 300}
        if show_missing:
            query["showMissing"] = "true"
        if token:
            query["pageToken"] = token
        page = call(f"{API}{ROOT}/{urllib.parse.quote(path)}?{urllib.parse.urlencode(query)}")
        result += page.get("documents", [])
        token = page.get("nextPageToken")
        if not token:
            return result


def doc_id(doc):
    return doc["name"].rsplit("/", 1)[1]


def by_id(path):
    return {doc_id(d): d for d in documents(path)}


def string(fields, key):
    return fields.get(key, {}).get("stringValue")


def convert_category(fields):
    if set(fields) - CATEGORY_FIELDS:
        raise ValueError("незнакомое поле")
    if "name" in fields and "stringValue" not in fields["name"]:
        raise ValueError("название не строка")
    result = {"archived": {"booleanValue": False}}
    if "name" in fields:
        result["name"] = fields["name"]
    return result


def convert_spending(fields):
    if set(fields) - SPENDING_FIELDS:
        raise ValueError("незнакомое поле")
    date = string(fields, "date")
    if date is None or not re.fullmatch(r"\d\d\.\d\d\.\d{4} \d\d:\d\d:\d\d", date):
        raise ValueError("нет даты или другой формат")
    parsed = datetime.datetime.strptime(date, "%d.%m.%Y %H:%M:%S")  # несуществующая дата — ValueError
    amount = fields.get("spentAmount", {}).get("integerValue")
    if amount is None or not -2**31 <= int(amount) < 2**31:
        raise ValueError("сумма отсутствует или не целое число")
    for key in ("categoryID", "note"):
        if key in fields and "stringValue" not in fields[key] and "nullValue" not in fields[key]:
            raise ValueError(f"{key} не строка")
    result = {
        "date": {"stringValue": parsed.strftime("%Y-%m-%dT%H:%M:%S")},
        "amount": {"integerValue": amount},
        "note": {"stringValue": string(fields, "note") or ""},
    }
    if string(fields, "categoryID") is not None:
        result["categoryID"] = fields["categoryID"]
    return result


def months(docs, date_field, amount_field, month_of):
    """количество и сумма по месяцам прямо из документов коллекции"""
    result = collections.defaultdict(lambda: [0, 0])
    for d in docs:
        fields = d.get("fields", {})
        key = month_of(string(fields, date_field) or "")
        result[key][0] += 1
        result[key][1] += int(fields.get(amount_field, {}).get("integerValue", 0))
    return result


def check(base):
    """сверяет одну базу; возвращает число расхождений и записи для создания"""
    old_categories = by_id(f"{base}/categories")
    old_spendings = by_id(f"{base}/spendings")
    new_categories = by_id(f"{base}/categories_v2")
    new_spendings = by_id(f"{base}/spendings_v2")
    if old_categories.pop(UNKNOWN_CATEGORY_ID, None):
        print(f"  служебная категория «{UNKNOWN_CATEGORY_ID}» не переносится")

    problems, writes, differences = [], [], 0
    for name, old, new, convert in (
        ("categories", old_categories, new_categories, convert_category),
        ("spendings", old_spendings, new_spendings, convert_spending),
    ):
        missing, different, same = [], [], 0
        for key, doc in old.items():
            try:
                fields = convert(doc.get("fields", {}))
            except ValueError as e:
                problems.append(f"{name}/{key}: {e}")
                continue
            if key not in new:
                missing.append(key)
                writes.append({"update": {"name": f"{ROOT}/{base}/{name}_v2/{key}", "fields": fields},
                               "currentDocument": {"exists": False}})
            elif new[key].get("fields", {}) != fields:
                different.append(key)
            else:
                same += 1
        extra = [key for key in new if key not in old]
        print(f"  {name}: перенести {len(missing)}, совпало {same}, отличается {len(different)}, лишних в v2 {len(extra)}")
        for key in different:
            print(f"    отличается {key}: старый {old[key].get('updateTime')}, v2 {new[key].get('updateTime')}")
        for key in extra:
            print(f"    лишний в v2: {key}")
        differences += len(missing) + len(different) + len(extra)

    legacy = [d.get("fields", {}) for d in old_spendings.values() if "category" in d.get("fields", {})]
    without_id = sum(1 for f in legacy if string(f, "categoryID") is None)
    print(f"  со старым полем category: {len(legacy)}, из них без categoryID (станут unknown): {without_id}")
    for title, categories, spendings in (("старых", old_categories, old_spendings), ("v2", new_categories, new_spendings)):
        lost = sum(1 for d in spendings.values()
                   if string(d.get("fields", {}), "categoryID") not in (None, UNKNOWN_CATEGORY_ID, *categories))
        print(f"  расходов из {title} со ссылкой на несуществующую категорию: {lost}")

    old_months = months(old_spendings.values(), "date", "spentAmount", lambda d: f"{d[6:10]}-{d[3:5]}")
    new_months = months(new_spendings.values(), "date", "amount", lambda d: d[:7])
    wrong = sorted(m for m in set(old_months) | set(new_months) if old_months.get(m) != new_months.get(m))
    for m in wrong:
        old, new = old_months.get(m, [0, 0]), new_months.get(m, [0, 0])
        print(f"  месяц {m}: записей {old[0]} → {new[0]}, разница суммы {new[1] - old[1]}")
    print(f"  месяцев с расхождениями: {len(wrong)}")
    return differences + len(wrong), writes, problems


def check_all():
    total, writes, problems = 0, [], []
    for entry in documents("entry_point", show_missing=True):
        base = f"entry_point/{doc_id(entry)}"
        print(base)
        count, base_writes, base_problems = check(base)
        total += count
        writes += base_writes
        problems += base_problems
    return total, writes, problems


def main():
    global TOKEN
    if sys.argv[1:] not in ([], ["--write"]):
        raise SystemExit("использование: migrate_to_v2.py [--write]")
    TOKEN = subprocess.check_output(["gcloud", "auth", "print-access-token"], text=True).strip()
    print(f"проект {TARGET}")
    total, writes, problems = check_all()
    if problems:
        print("Неожиданные данные, ничего не записано:", *problems, sep="\n  ")
        sys.exit(1)
    if sys.argv[1:] == ["--write"] and writes:
        for i in range(0, len(writes), 400):
            call(f"{API}{ROOT}:commit", {"writes": writes[i:i + 400]})
        print(f"\nсоздано документов: {len(writes)}; повторная сверка")
        total, writes, problems = check_all()
    if total or problems:
        print("\nЕСТЬ РАСХОЖДЕНИЯ")
        sys.exit(1)
    print("\nрасхождений нет")


if __name__ == "__main__":
    main()
