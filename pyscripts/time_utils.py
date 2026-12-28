from datetime import datetime
from zoneinfo import ZoneInfo


PURDUE_TIMEZONE = ZoneInfo("America/Indiana/Indianapolis")


def purdue_now():
    return datetime.now(PURDUE_TIMEZONE)


def purdue_today():
    return purdue_now().date()
