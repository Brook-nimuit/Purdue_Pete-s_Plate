import json
from pathlib import Path

from parser import parse_menu_data
from recommendations import (
    calculate_remaining_targets,
    get_recommendation,
    load_user_profile,
    macro_total,
)
from scraper import fetch_menu, get_scheduled_period
from time_utils import purdue_now, purdue_today

SCRIPT_DIR = Path(__file__).resolve().parent
LOG_FILE = SCRIPT_DIR / "logged_meals.json"
SUMMARY_FILE = SCRIPT_DIR / "daily_summary.json"
MENU_FILE = SCRIPT_DIR / "tower_menu_data.txt"


def _today():
    return purdue_today().isoformat()


def _load_log():
    try:
        with LOG_FILE.open("r", encoding="utf-8") as file:
            logs = json.load(file)
        return logs if isinstance(logs, list) else []
    except (FileNotFoundError, json.JSONDecodeError):
        return []


def clean_daily_data():
    today = _today()
    current_logs = [
        entry for entry in _load_log()
        if entry.get("date") == today
    ]
    with LOG_FILE.open("w", encoding="utf-8") as file:
        json.dump(current_logs, file, indent=4)

    try:
        with SUMMARY_FILE.open("r", encoding="utf-8") as file:
            summary = json.load(file)
        if summary.get("date") != today:
            SUMMARY_FILE.unlink()
    except (FileNotFoundError, json.JSONDecodeError, AttributeError):
        pass
    return current_logs


def _save_summary(logged_items, user):
    logged = macro_total(logged_items)
    remaining = calculate_remaining_targets(user, logged_items)
    summary = {
        "date": _today(),
        "logged": logged,
        "remaining": remaining,
        "target": {
            "calories": user.get("target_calories"),
            "protein_g": user.get("target_protein_g"),
            "carbs_g": user.get("target_carbs_g"),
            "fat_g": user.get("target_fat_g"),
        },
    }
    with SUMMARY_FILE.open("w", encoding="utf-8") as file:
        json.dump(summary, file, indent=4)


def log_meals(selected_items, meal_type="breakfast", user=None):
    timestamp = purdue_now()
    log_entry = {
        "timestamp": timestamp.strftime("%Y-%m-%d %H:%M:%S"),
        "date": timestamp.date().isoformat(),
        "meal_type": meal_type,
        "items": selected_items,
    }

    logs = clean_daily_data()
    logs.append(log_entry)
    with LOG_FILE.open("w", encoding="utf-8") as file:
        json.dump(logs, file, indent=4)

    user = user or load_user_profile()
    if user:
        logged_items = [
            item for entry in logs for item in entry.get("items", [])
        ]
        _save_summary(logged_items, user)

    print(f"\nSuccess! Logged {len(selected_items)} item(s) at "
          f"{log_entry['timestamp']}.")


def get_logged_items(logs=None):
    logs = logs if logs is not None else clean_daily_data()
    return [
        item for entry in logs for item in entry.get("items", [])
    ]


def get_logged_meal_types(logs=None):
    logs = logs if logs is not None else clean_daily_data()
    return {
        entry.get("meal_type")
        for entry in logs
        if entry.get("meal_type")
    }


def display_full_menu(menu_items, meal_type="breakfast"):
    print(f"\n--- FULL TOWER DINING {meal_type.upper()} MENU ---")
    for index, item in enumerate(menu_items, start=2):
        print(f"[{index}] {item['name']} | {item['calories']} cal | "
              f"{item['protein_g']}g P | {item['carbs_g']}g C | "
              f"{item['fat_g']}g F")
    print("----------------------------------------\n")
    return menu_items


def main():
    meal_type = get_scheduled_period()
    if meal_type is None:
        print("No menu period is scheduled before 7:00 AM Purdue time.")
        return

    fetch_result = fetch_menu(
        meal_type=meal_type,
        output_path=MENU_FILE,
    )
    if fetch_result is None:
        print("Tower Dining is closed today.")
        return
    if not fetch_result:
        return

    clean_daily_data()
    user = load_user_profile()
    if user is None:
        print("Run the onboarding script first!")
        return

    menu_items = parse_menu_data(MENU_FILE, meal_type)
    if not menu_items:
        print(f"No {meal_type} items are available for today's live menu.")
        return

    logs = clean_daily_data()
    recommended_plate = get_recommendation(
        meal_type,
        logged_items=get_logged_items(logs),
        logged_meal_types=get_logged_meal_types(logs),
        menu_items=menu_items,
        user=user,
    )
    display_full_menu(menu_items, meal_type)

    print("[1] Log the entire Recommended Plate")
    print("[2+] Log individual items (comma-separated, e.g., 2, 5, 8)")
    choice = input("\nEnter your choice (or 'q' to quit): ").strip()
    if choice.lower() == 'q':
        return

    selected_items = []
    if choice == '1':
        selected_items = recommended_plate
    else:
        try:
            indices = [int(x.strip()) for x in choice.split(",")]
            for idx in indices:
                if 2 <= idx <= len(menu_items) + 1:
                    selected_items.append(menu_items[idx - 2])
        except ValueError:
            print("Invalid input. Please enter numbers separated by commas.")
            return

    if selected_items:
        log_meals(selected_items, meal_type, user)
    else:
        print("No valid items selected.")


if __name__ == "__main__":
    main()
