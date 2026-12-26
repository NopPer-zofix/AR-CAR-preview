import pytest


@pytest.mark.parametrize("path", ["/api/v1/models/suv.glb", "/api/v1/images/suv.png"])
def test_files_are_cached_and_revalidated(client, path):
    first = client.get(path)
    assert first.status_code == 200
    assert first.headers["cache-control"] == "public, max-age=3600"

    again = client.get(path, headers={"If-None-Match": first.headers["etag"]})
    assert again.status_code == 304
    assert again.headers["cache-control"] == "public, max-age=3600"
    assert again.content == b""


def test_missing_file_is_not_cached(client):
    assert "cache-control" not in client.get("/api/v1/models/missing.glb").headers
