import json
from pathlib import Path
from parser import parse_menu_data

SCRIPT_DIR = Path(__file__).resolve().parent
USER_FILE = SCRIPT_DIR / "user_data.txt"
MENU_FILE = SCRIPT_DIR / "tower_menu_data.txt"


def _number(value):
    try:
        return float(value)
    except (TypeError, ValueError):
        return 0.0


def load_user_profile(user_file=USER_FILE):
    try:
        with open(user_file, "r", encoding="utf-8") as file:
            return json.load(file)
    except FileNotFoundError:
        return None


def macro_total(items):
    return {
        "calories": sum(_number(item.get("calories")) for item in items),
        "protein_g": sum(_number(item.get("protein_g")) for item in items),
        "carbs_g": sum(_number(item.get("carbs_g")) for item in items),
        "fat_g": sum(_number(item.get("fat_g")) for item in items),
    }


def calculate_remaining_targets(user, logged_items):
    # This subtracts everything the user already logged from their daily target.
    # We cap it at zero so an over-target day doesn't create negative targets.
    logged = macro_total(logged_items)
    targets = {
        "calories": _number(user.get("target_calories")),
        "protein_g": _number(user.get("target_protein_g")),
        "carbs_g": _number(user.get("target_carbs_g")),
        "fat_g": _number(user.get("target_fat_g")),
    }
    return {
        key: max(0.0, value - logged[key])
        for key, value in targets.items()
    }


def calculate_meal_targets(
    user,
    logged_items,
    meal_type,
    logged_meal_types=None,
):
    total_targets = {
        "calories": _number(user.get("target_calories")),
        "protein_g": _number(user.get("target_protein_g")),
        "carbs_g": _number(user.get("target_carbs_g")),
        "fat_g": _number(user.get("target_fat_g")),
    }
    meals = max(1, int(user.get("meals_per_day", 3)))

    if meal_type.lower() == "breakfast":
        # Breakfast starts with the full daily target split across every meal.
        return {
            key: value / meals
            for key, value in total_targets.items()
        }

    remaining = calculate_remaining_targets(user, logged_items)
    # A logged meal type is counted once, even if the user logged several items
    # from that meal. The remaining target is then split across unfinished meals.
    logged_meal_count = len(set(logged_meal_types or []))
    unfinished_meals = max(1, meals - logged_meal_count)
    return {
        key: value / unfinished_meals
        for key, value in remaining.items()
    }


def recommend_plate(menu_items, targets):
    remaining = dict(targets)
    plate = []
    # For the MVP, protein is the first priority when sorting the menu.
    sorted_items = sorted(
        menu_items,
        key=lambda item: _number(item.get("protein_g")),
        reverse=True,
    )

    for item in sorted_items:
        macros = {
            "calories": _number(item.get("calories")),
            "protein_g": _number(item.get("protein_g")),
            "carbs_g": _number(item.get("carbs_g")),
            "fat_g": _number(item.get("fat_g")),
        }
        # We only add an item if every macro fits inside the remaining target.
        if all(macros[key] <= remaining[key] for key in remaining):
            plate.append(item)
            for key in remaining:
                remaining[key] -= macros[key]
    return plate


def get_recommendation(
    meal_type="breakfast",
    logged_items=None,
    logged_meal_types=None,
    menu_items=None,
    user=None,
):
    user = user or load_user_profile()
    if user is None:
        print("Run the onboarding script first!")
        return []

    if menu_items is None:
        menu_items = parse_menu_data(MENU_FILE, meal_type)

    targets = calculate_meal_targets(
        user,
        logged_items or [],
        meal_type,
        logged_meal_types,
    )

    plate = recommend_plate(menu_items, targets)
    totals = macro_total(plate)
    goal_map = {"1": "CUT", "2": "BULK", "3": "MAINTAIN"}
    goal_word = goal_map.get(user.get("goal_choice", "3"), "MAINTAIN")

    print(f"\n--- Pete's {meal_type.title()} Plate ---")
    print(f"Goal: {goal_word} | Remaining targets: "
          f"{int(targets['calories'])} cal, "
          f"{int(targets['protein_g'])}g P, "
          f"{int(targets['carbs_g'])}g C, "
          f"{int(targets['fat_g'])}g F\n")
    for item in plate:
        print(f"- {item['name']} ({item['calories']} cal, "
              f"{item['protein_g']}g P, {item['carbs_g']}g C, "
              f"{item['fat_g']}g F)")
    print(f"\nPlate totals: {int(totals['calories'])} cal | "
          f"{int(totals['protein_g'])}g P | "
          f"{int(totals['carbs_g'])}g C | "
          f"{int(totals['fat_g'])}g F")
    print("-------------------------------------------\n")
    return plate


if __name__ == "__main__":
    get_recommendation()
