import json
import sys
import unittest
from datetime import datetime
from pathlib import Path
from unittest.mock import MagicMock, patch
from zoneinfo import ZoneInfo

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "pyscripts"))

import menu_reader
import scraper


class FakeTable:
    def __init__(self, rows=None):
        self.rows = list(rows or [])
        self.deleted = []
        self.inserted = []
        self.upserted = False

    def upsert(self, row, on_conflict=None):
        self.rows.append(row)
        self.upserted = True
        return self

    def select(self, *args):
        return self

    def eq(self, *args):
        return self

    def order(self, *args):
        return self

    def execute(self):
        if self.inserted:
            return MagicMock(data=self.inserted)
        if self.upserted:
            return MagicMock(data=[{"id": "period-1"}])
        if self.rows:
            return MagicMock(data=self.rows)
        return MagicMock(data=[])

    def delete(self):
        return self

    def insert(self, rows):
        self.inserted = rows
        return self


class FakeClient:
    def __init__(self):
        self.tables = {}

    def table(self, name):
        return self.tables.setdefault(name, FakeTable())


class ScraperTests(unittest.TestCase):
    def test_schedule_boundaries(self):
        zone = ZoneInfo("America/Indiana/Indianapolis")
        cases = (
            (6, 59, None),
            (7, 0, "breakfast"),
            (10, 59, "breakfast"),
            (11, 0, "lunch"),
            (15, 59, "lunch"),
            (16, 0, "dinner"),
        )
        for hour, minute, expected in cases:
            with self.subTest(hour=hour, minute=minute):
                value = datetime(2026, 12, 4, hour, minute, tzinfo=zone)
                self.assertEqual(scraper.get_scheduled_period(value), expected)

    def test_scheduled_boundary_window(self):
        zone = ZoneInfo("America/Indiana/Indianapolis")
        self.assertTrue(scraper.is_scheduled_boundary(
            datetime(2026, 12, 4, 7, 5, tzinfo=zone)
        ))
        self.assertFalse(scraper.is_scheduled_boundary(
            datetime(2026, 12, 4, 8, 5, tzinfo=zone)
        ))

    def test_closed_date_returns_without_requesting_menu(self):
        with patch.object(scraper, "discover_periods", return_value={}):
            with patch.object(scraper.requests, "get") as get:
                self.assertIsNone(scraper.fetch_menu(
                    menu_date="2026-12-04",
                    meal_type="dinner",
                    output_path=Path("tests") / ".unused-menu.json",
                ))
                get.assert_not_called()

    def test_local_only_fetch_does_not_initialize_supabase(self):
        period = {
            "id": "dinner-id",
            "categories": [{"items": [{"id": "item"}]}],
        }
        response = MagicMock()
        response.json.return_value = {"period": period}
        output = Path("tests") / ".local-menu.json"
        try:
            with patch.object(
                scraper, "discover_periods", return_value={"dinner": "dinner-id"}
            ), patch.object(
                scraper.requests, "get", return_value=response
            ), patch.object(
                scraper, "write_menu_to_supabase"
            ) as write, patch.object(
                scraper, "get_supabase_client"
            ) as client:
                self.assertTrue(scraper.fetch_menu(
                    menu_date="2026-12-04",
                    output_path=output,
                    meal_type="dinner",
                ))
                write.assert_not_called()
                client.assert_not_called()
                payload = json.loads(output.read_text(encoding="utf-8"))
                self.assertEqual(payload["date"], "2026-12-04")
        finally:
            output.unlink(missing_ok=True)

    def test_fake_historical_date_write_uses_explicit_date(self):
        period = {
            "id": "dinner-id",
            "categories": [{"items": [{"id": "item"}]}],
        }
        response = MagicMock()
        response.json.return_value = {"period": period}
        output = Path("tests") / ".historical-menu.json"
        try:
            with patch.object(
                scraper, "discover_periods", return_value={"dinner": "dinner-id"}
            ), patch.object(
                scraper.requests, "get", return_value=response
            ), patch.object(scraper, "write_menu_to_supabase") as write:
                self.assertTrue(scraper.fetch_menu(
                    menu_date="2026-12-04",
                    output_path=output,
                    meal_type="dinner",
                    write_to_supabase=True,
                ))
                payload = write.call_args.args[0]
                self.assertEqual(payload["date"], "2026-12-04")
                self.assertEqual(payload["period"], "dinner")
        finally:
            output.unlink(missing_ok=True)

    def test_shared_supabase_read_and_write(self):
        client = FakeClient()
        writer_period = client.table("menu_periods")
        writer_items = client.table("menu_items")
        payload = {
            "locationId": "5873e3933191a200e44efecf",
            "date": "2026-12-04",
            "period": "dinner",
            "menus": {
                "dinner": {
                    "categories": [{
                        "items": [{"id": "item", "name": "Soup"}]
                    }]
                }
            },
        }
        scraper.write_menu_to_supabase(payload, "dinner-id", client=client)
        self.assertEqual(writer_period.rows[0]["menu_date"], "2026-12-04")
        self.assertEqual(writer_items.inserted[0]["name"], "Soup")

        read_period = FakeTable([{"id": "period-1", "status": "open"}])
        read_items = FakeTable([{"name": "Soup"}])
        read_client = MagicMock()
        read_client.table.side_effect = lambda name: {
            "menu_periods": read_period,
            "menu_items": read_items,
        }[name]
        result = menu_reader.read_shared_menu(
            "2026-12-04", "dinner", client=read_client
        )
        self.assertEqual(result["items"][0]["name"], "Soup")


if __name__ == "__main__":
    unittest.main()
