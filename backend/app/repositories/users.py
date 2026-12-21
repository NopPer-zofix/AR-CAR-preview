from datetime import timedelta
from uuid import UUID

from psycopg import Connection

REFRESH_TOKEN_LIFETIME = timedelta(days=30)
# A client that lost the response may retry with the same token.
REFRESH_RETRY_WINDOW = timedelta(seconds=30)


def find_by_email(db: Connection, email: str) -> dict | None:
    return db.execute("SELECT id, password_hash FROM users WHERE email = %s", (email,)).fetchone()


def find_id_by_google_sub(db: Connection, google_sub: str) -> UUID | None:
    row = db.execute("SELECT id FROM users WHERE google_sub = %s", (google_sub,)).fetchone()
    return row and row["id"]


def create(
    db: Connection,
    email: str,
    display_name: str,
    password_hash: str | None = None,
    google_sub: str | None = None,
) -> UUID | None:
    row = db.execute(
        """
        INSERT INTO users (email, display_name, password_hash, google_sub)
        VALUES (%s, %s, %s, %s)
        ON CONFLICT DO NOTHING
        RETURNING id
        """,
        (email, display_name, password_hash, google_sub),
    ).fetchone()
    return row and row["id"]


def add_refresh_token(db: Connection, user_id: UUID, family_id: UUID, token_hash: bytes) -> None:
    db.execute("DELETE FROM refresh_tokens WHERE user_id = %s AND expires_at < now()", (user_id,))
    db.execute(
        """
        INSERT INTO refresh_tokens (token_hash, user_id, family_id, expires_at)
        VALUES (%s, %s, %s, now() + %s)
        """,
        (token_hash, user_id, family_id, REFRESH_TOKEN_LIFETIME),
    )


def use_refresh_token(db: Connection, token_hash: bytes) -> dict | None:
    return db.execute(
        """
        UPDATE refresh_tokens SET used_at = coalesce(used_at, now())
        WHERE token_hash = %s AND expires_at > now() AND (used_at IS NULL OR used_at > now() - %s)
        RETURNING user_id, family_id
        """,
        (token_hash, REFRESH_RETRY_WINDOW),
    ).fetchone()


def revoke_family_of_reused_token(db: Connection, token_hash: bytes) -> None:
    db.execute(
        """
        DELETE FROM refresh_tokens WHERE family_id = (
            SELECT family_id FROM refresh_tokens WHERE token_hash = %s AND used_at IS NOT NULL
        )
        """,
        (token_hash,),
    )
