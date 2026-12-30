from supabase_client import get_supabase_public_client


LOCATION_ID = "5873e3933191a200e44efecf"


def read_shared_menu(menu_date, meal_type, client=None):
    """Read one shared Tower Dining period and its normalized menu items."""
    client = client or get_supabase_public_client()

    period_response = client.table("menu_periods").select(
        "id,status"
    ).eq(
        "location_id",
        LOCATION_ID,
    ).eq(
        "menu_date",
        menu_date,
    ).eq(
        "period_type",
        meal_type,
    ).execute()

    if not period_response.data:
        return None

    period = period_response.data[0]
    if period.get("status") != "open":
        return None

    item_response = client.table("menu_items").select(
        "source_item_id,name,portion,"
        "calories,protein_g,carbs_g,fat_g,sort_order"
    ).eq(
        "menu_period_id",
        period["id"],
    ).order(
        "sort_order",
    ).execute()

    return {
        "date": menu_date,
        "period": meal_type,
        "items": item_response.data,
    }
