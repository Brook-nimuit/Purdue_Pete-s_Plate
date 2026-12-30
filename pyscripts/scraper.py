from curl_cffi import requests
import argparse
import certifi
import json
import shutil
import tempfile
from pathlib import Path
from time_utils import purdue_now, purdue_today
from supabase_client import get_supabase_client

TOWER_DINING_URL = "https://apiv4.dineoncampus.com/locations/5873e3933191a200e44efecf/menu" 
PERIODS_URL = "https://apiv4.dineoncampus.com/locations/5873e3933191a200e44efecf/periods"
SCRIPT_DIR = Path(__file__).resolve().parent
MENU_FILE = SCRIPT_DIR / "tower_menu_data.txt"
MEAL_NAMES = ("breakfast", "lunch", "dinner")

headers = {
    'accept': 'application/json',
    'origin': 'https://dineoncampus.com',
    'referer': 'https://dineoncampus.com/',
    'user-agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36',
    'x-visitor-id': 'ab171535-5335-4b95-9642-806efa2cce50'
}

params = {'locale': 'en'}
PERIOD_START_HOURS = {
    "breakfast": 7,
    "lunch": 11,
    "dinner": 16,
}


def _ascii_cacert():
    """Copy certifi's bundle to a path curl_cffi can encode on Windows."""
    target = Path(tempfile.gettempdir()) / "purdue_petes_plate_cacert.pem"
    if not target.exists():
        shutil.copyfile(certifi.where(), target)
    return str(target)


def _meal_name(period):
    searchable = " ".join(
        str(period.get(key, ""))
        for key in ("name", "slug")
    ).lower()
    for meal_name in MEAL_NAMES:
        if meal_name in searchable:
            return meal_name
    return None


def get_scheduled_period(purdue_time=None):
    """Return the active menu period for Purdue's local time."""
    purdue_time = purdue_time or purdue_now()
    if purdue_time.hour < PERIOD_START_HOURS["breakfast"]:
        return None
    if purdue_time.hour < PERIOD_START_HOURS["lunch"]:
        return "breakfast"
    if purdue_time.hour < PERIOD_START_HOURS["dinner"]:
        return "lunch"
    return "dinner"


def is_scheduled_boundary(purdue_time=None):
    """Return true when Purdue time is inside a 10-minute scrape window."""
    purdue_time = purdue_time or purdue_now()
    return (
        purdue_time.hour in PERIOD_START_HOURS.values()
        and purdue_time.minute < 10
    )


def discover_periods(menu_date):
    """Discover period IDs for a menu date."""
    discovered = {}
    try:
        response = requests.get(
            PERIODS_URL,
            params={"date": menu_date, "locale": "en"},
            headers=headers,
            impersonate="chrome",
            verify=_ascii_cacert(),
        )
        response.raise_for_status()
        payload = response.json()
        periods = payload.get("periods", [])
        if isinstance(periods, list):
            for period in periods:
                meal_name = _meal_name(period)
                if meal_name:
                    discovered[meal_name] = (
                        period.get("id") or period.get("slug") or meal_name
                    )
    except Exception as exc:
        raise RuntimeError(
            f"Could not discover periods for {menu_date}"
        ) from exc

    return discovered


def fetch_menu(
    menu_date=None,
    output_path=MENU_FILE,
    meal_type=None,
    purdue_time=None,
    write_to_supabase=False,
):
    meal_type = meal_type or get_scheduled_period(purdue_time)
    if meal_type not in MEAL_NAMES:
        print("No menu period is scheduled before 7:00 AM Purdue time.")
        return False

    print(f"Pulling live Tower Dining {meal_type} menu ...")
    output_path = Path(output_path)
    temp_path = output_path.with_suffix(output_path.suffix + ".tmp")

    menu_date = menu_date or purdue_today()
    if hasattr(menu_date, "isoformat"):
        menu_date = menu_date.isoformat()

    try:
        periods = discover_periods(menu_date)
        period_id = periods.get(meal_type)
        if not period_id:
            return None
        request_params = dict(params)
        request_params.update({
            "date": menu_date,
            "period": period_id,
        })
        response = requests.get(
            TOWER_DINING_URL,
            params=request_params,
            headers=headers,
            impersonate="chrome",
            verify=_ascii_cacert(),
        )
        response.raise_for_status()
        payload = response.json()
        period = payload.get("period")
        if (
            not isinstance(period, dict)
            or not isinstance(period.get("categories"), list)
            or period.get("id") != period_id
            or not any(
                category.get("items")
                for category in period["categories"]
                if isinstance(category, dict)
            )
        ):
            raise ValueError(
                f"The {meal_type} response did not contain menu items"
            )

        payload = {
            "locationId": "5873e3933191a200e44efecf",
            "date": menu_date,
            "period": meal_type,
            "scraped_at": purdue_now().isoformat(),
            "menus": {meal_type: period},
        }

        with temp_path.open("w", encoding="utf-8") as file:
            json.dump(payload, file, indent=4)
        temp_path.replace(output_path)

        if write_to_supabase:
            write_menu_to_supabase(payload, period_id)

        print(f"Success saved live {meal_type} menu for {menu_date}.")
        return True
    except Exception as e:
        temp_path.unlink(missing_ok=True)
        print(f"Failed to scrape data: {e}")
        return False


def _number(value):
    try:
        return float(value)
    except (TypeError, ValueError):
        return 0


def _menu_item_rows(period):
    rows = []
    seen_source_ids = set()
    for category in period.get("categories", []):
        for item in category.get("items", []):
            source_item_id = item.get("id") or item.get("slug")
            if not source_item_id:
                continue
            source_item_id = str(source_item_id)
            if source_item_id in seen_source_ids:
                continue
            seen_source_ids.add(source_item_id)

            nutrients = {
                nutrient.get("name"): nutrient.get("value")
                for nutrient in item.get("nutrients", [])
                if isinstance(nutrient, dict)
            }
            rows.append({
                "source_item_id": source_item_id,
                "name": item.get("name") or "",
                "portion": item.get("portion"),
                "calories": _number(item.get("calories")),
                "protein_g": _number(nutrients.get("Protein (g)")),
                "carbs_g": _number(
                    nutrients.get("Total Carbohydrates (g)")
                ),
                "fat_g": _number(nutrients.get("Total Fat (g)")),
                "sort_order": len(rows),
            })
    return rows


def write_menu_to_supabase(payload, period_id, client=None):
    """Upsert one open period and replace only its normalized menu items."""
    meal_type = payload.get("period")
    menus = payload.get("menus")
    menu_period = menus.get(meal_type) if isinstance(menus, dict) else None
    menu_date = payload.get("date")
    location_id = payload.get("locationId")
    if (
        not isinstance(menu_period, dict)
        or meal_type not in MEAL_NAMES
        or not menu_date
        or not location_id
    ):
        raise ValueError("Invalid menu payload for Supabase write")

    client = client or get_supabase_client()
    period_response = client.table("menu_periods").upsert(
        {
            "location_id": location_id,
            "menu_date": menu_date,
            "period_type": meal_type,
            "status": "open",
            "source_period_id": str(period_id),
            "fetched_at": purdue_now().isoformat(),
        },
        on_conflict="location_id,menu_date,period_type",
    ).select("id").execute()

    if not period_response.data:
        raise RuntimeError("Supabase did not return the menu period ID")
    menu_period_uuid = period_response.data[0]["id"]

    client.table("menu_items").delete().eq(
        "menu_period_id",
        menu_period_uuid,
    ).execute()

    rows = _menu_item_rows(menu_period)
    if rows:
        for row in rows:
            row["menu_period_id"] = menu_period_uuid
        client.table("menu_items").insert(rows).execute()

if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        description="Fetch and optionally share a Tower Dining menu."
    )
    parser.add_argument(
        "--date",
        dest="menu_date",
        help="Menu date (YYYY-MM-DD); defaults to today's Purdue date.",
    )
    parser.add_argument(
        "--period",
        choices=MEAL_NAMES,
        help="Meal period; defaults to the period active in Purdue time.",
    )
    parser.add_argument(
        "--write-supabase",
        action="store_true",
        help="Also upsert the fetched menu into shared Supabase data.",
    )
    parser.add_argument(
        "--scheduled-only",
        action="store_true",
        help="Skip runs that are not inside a scheduled meal-period window.",
    )
    args = parser.parse_args()
    if args.scheduled_only and not is_scheduled_boundary():
        print("No scheduled menu scrape is due at this time.")
        raise SystemExit(0)
    fetch_menu(
        menu_date=args.menu_date,
        meal_type=args.period,
        write_to_supabase=args.write_supabase,
    )