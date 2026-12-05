import os
import re
import sys
import json
import pymupdf
from PIL import Image


pdf = sys.argv[1]
filename = os.path.basename(pdf).lower()

# Extract date from filename
date_match = re.search(r"\d{4}-\d{2}-\d{2}", filename)

if not date_match:
    raise ValueError("Filename must contain a date in YYYY-MM-DD format.")

date = date_match.group()

# Determine category / R2 prefix from filename
if filename.startswith("nifty50"):
    category = "NIFTY50"
    r2_prefix = "nifty50"
elif filename.startswith("nasdaq100"):
    category = "NASDAQ100"
    r2_prefix = "nasdaq100"
else:
    raise ValueError(
        "Filename must begin with either 'nifty50' or 'nasdaq100'."
    )

# Create local output directory
os.makedirs(date, exist_ok=True)

# Convert PDF pages to WebP
pdf_document = pymupdf.open(pdf)

images = []

for page_no, page in enumerate(pdf_document, 1):
    pixmap = page.get_pixmap(dpi=150, alpha=False)

    image = Image.frombytes(
        "RGB",
        [pixmap.width, pixmap.height],
        pixmap.samples
    )

    filename = f"{page_no:03}.webp"
    image.save(f"{date}/{filename}")

    images.append({
        "order": page_no,
        "r2Key": f"images/{r2_prefix}/{date}/{filename}"
    })

pdf_document.close()

# Build JSON output
output = {
    "PK": f"CONTENT#{category}",
    "SK": date,
    "category": category,
    "date": date,
    "images": images,
    "research": {
        "r2Key": f"research/{r2_prefix}/{date}/research.pdf"
    },
    "type": "DAILY_CONTENT"
}

# Display JSON
print(json.dumps(output, indent=2))
