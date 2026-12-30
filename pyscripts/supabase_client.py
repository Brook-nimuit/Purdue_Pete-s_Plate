import os
from pathlib import Path
from urllib.parse import urlsplit, urlunsplit


SUPABASE_DIR = Path(__file__).resolve().parents[1] / "supabase"
ENV_FILES = (
    SUPABASE_DIR / ".gitignore" / ".env",
    SUPABASE_DIR / ".env",
)


def _read_env_file(path):
    values = {}
    with path.open("r", encoding="utf-8") as env_file:
        for line in env_file:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            value = value.strip()
            if (
                len(value) >= 2
                and value[0] == value[-1]
                and value[0] in ("'", '"')
            ):
                value = value[1:-1]
            values[key.strip()] = value
    return values


def _project_url(url):
    parsed = urlsplit(url)
    path = parsed.path.rstrip("/")
    rest_suffix = "/rest/v1"
    if path.endswith(rest_suffix):
        path = path[:-len(rest_suffix)]
    return urlunsplit((parsed.scheme, parsed.netloc, path, "", ""))


def _load_values():
    values = {}
    for env_file in ENV_FILES:
        if env_file.exists():
            values = _read_env_file(env_file)
            break
    return values


def get_supabase_client():
    """Create a server-only client from the scraper's protected env file."""
    values = _load_values()

    url = os.environ.get("SUPABASE_URL") or values.get("SUPABASE_URL")
    secret_key = (
        os.environ.get("SUPABASE_SECRET_KEY")
        or values.get("SUPABASE_SECRET_KEY")
    )
    missing = [
        key
        for key, value in (
            ("SUPABASE_URL", url),
            ("SUPABASE_SECRET_KEY", secret_key),
        )
        if not value
    ]
    if missing:
        raise RuntimeError(
            "Missing server Supabase values: "
            + ", ".join(missing)
        )

    from supabase import create_client

    return create_client(
        _project_url(url),
        secret_key,
    )


def get_supabase_public_client():
    """Create a client using the publishable key for menu reads."""
    values = _load_values()

    url = os.environ.get("SUPABASE_URL") or values.get("SUPABASE_URL")
    publishable_key = (
        os.environ.get("SUPABASE_PUBLISHABLE_KEY")
        or values.get("SUPABASE_PUBLISHABLE_KEY")
    )
    missing = [
        key
        for key, value in (
            ("SUPABASE_URL", url),
            ("SUPABASE_PUBLISHABLE_KEY", publishable_key),
        )
        if not value
    ]
    if missing:
        raise RuntimeError(
            "Missing client Supabase values: "
            + ", ".join(missing)
        )

    from supabase import create_client

    return create_client(
        _project_url(url),
        publishable_key,
    )
