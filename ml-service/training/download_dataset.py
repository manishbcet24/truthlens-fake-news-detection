"""Download the pinned academic dataset revision into ignored local data storage."""

from __future__ import annotations

import argparse
import shutil
import tempfile
import urllib.request
from pathlib import Path

DATASET_ID = "fauxNeuz/RealFakeNews"
REVISION = "8deba33"
FILE_NAME = "RealFakeNews.csv"


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=Path("data/raw") / FILE_NAME)
    args = parser.parse_args()

    output: Path = args.output
    output.parent.mkdir(parents=True, exist_ok=True)
    if output.exists():
        raise FileExistsError(f"Refusing to overwrite existing dataset file: {output}")

    url = (
        "https://huggingface.co/datasets/"
        f"{DATASET_ID}/resolve/{REVISION}/{FILE_NAME}?download=true"
    )
    request = urllib.request.Request(url, headers={"User-Agent": "TruthLens-Academic-Project/1.0"})
    with urllib.request.urlopen(request, timeout=60) as response:
        if response.status != 200:
            raise RuntimeError(f"Dataset download returned HTTP {response.status}.")
        with tempfile.NamedTemporaryFile(
            mode="wb", dir=output.parent, prefix="truthlens-dataset-", suffix=".partial", delete=False
        ) as temporary:
            temp_path = Path(temporary.name)
            shutil.copyfileobj(response, temporary, length=1024 * 1024)

    if temp_path.stat().st_size == 0:
        temp_path.unlink(missing_ok=True)
        raise RuntimeError("Dataset download was empty.")
    temp_path.replace(output)
    print(f"Downloaded {DATASET_ID}@{REVISION} to {output} ({output.stat().st_size} bytes).")
    print("Review the dataset card and license before using or redistributing derived artifacts.")


if __name__ == "__main__":
    main()
