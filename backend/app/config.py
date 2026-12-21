import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    jwt_secret: str
    google_client_id: str | None

    @classmethod
    def from_env(cls) -> "Settings":
        jwt_secret = os.environ.get("JWT_SECRET", "")
        if len(jwt_secret) < 32:
            raise RuntimeError("JWT_SECRET must be at least 32 characters")
        return cls(jwt_secret, os.environ.get("GOOGLE_CLIENT_ID") or None)
