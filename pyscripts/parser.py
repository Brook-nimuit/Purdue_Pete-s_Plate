import json


MEAL_NAMES = ("breakfast", "lunch", "dinner")


def _parse_period(period):
    collection = []
    for category in period.get("categories", []):
        for item in category.get("items", []):
            nutrients = {
                nutrient.get("name"): nutrient.get("value")
                for nutrient in item.get("nutrients", [])
            }
            collection.append({
                "name": item.get("name"),
                "calories": item.get("calories"),
                "protein_g": nutrients.get("Protein (g)", "0"),
                "carbs_g": nutrients.get("Total Carbohydrates (g)", "0"),
                "fat_g": nutrients.get("Total Fat (g)", "0"),
            })
    return collection


def _period_meal_name(period):
    period_name = period.get("name") or period.get("slug") or ""
    category_names = " ".join(
        category.get("name", "") for category in period.get("categories", [])
    )
    searchable = f"{period_name} {category_names}".lower()
    for meal_name in MEAL_NAMES:
        if meal_name in searchable:
            return meal_name
    if period_name:
        return period_name.lower()
    return "menu"


def parse_menus(filepath):
    """Return a meal-name-to-items mapping for one or many API periods."""
    with open(filepath, 'r', encoding='utf-8') as file:
        data = json.load(file)

    menus = {}
    periods = data.get("periods")
    if isinstance(periods, list):
        for period in periods:
            menus[_period_meal_name(period)] = _parse_period(period)
    elif isinstance(data.get("period"), dict):
        period = data["period"]
        menus[_period_meal_name(period)] = _parse_period(period)
    elif isinstance(data.get("menus"), dict):
        for meal_name, period in data["menus"].items():
            menus[meal_name.lower()] = _parse_period(period)
    return menus


def parse_menu_data(filepath, meal_type=None):
    """Backward-compatible flattened parser, optionally selecting a meal."""
    menus = parse_menus(filepath)
    if meal_type:
        meal_type = meal_type.lower()
        if meal_type in menus:
            return menus[meal_type]
    if len(menus) == 1:
        return next(iter(menus.values()))
    if meal_type and meal_type in MEAL_NAMES:
        return []
    return [item for items in menus.values() for item in items]

if __name__ == "__main__":
    parsed_breakfast = parse_menu_data("tower_menu_data.txt", "breakfast")
    for meal in parsed_breakfast[:5]:
        print(meal)