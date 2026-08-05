"""
Regenerate labels.txt from class_mapping.txt in the exact order
TensorFlow uses (alphabetical folder names). Run after dataset generation.
"""
import os

DATASET_DIR = os.path.abspath("./Dataset")
ASSETS_DIR = os.path.abspath("./app/src/main/assets")
MAP_FILE = os.path.join(DATASET_DIR, "class_mapping.txt")
LABELS_FILE = os.path.join(ASSETS_DIR, "labels.txt")

def main():
    if not os.path.exists(MAP_FILE):
        print(f"Error: {MAP_FILE} not found.")
        return

    mapping = []
    with open(MAP_FILE, "r", encoding="utf-8") as f:
        for line in f:
            parts = line.strip().split("\t")
            if len(parts) == 2:
                mapping.append((parts[0], parts[1]))

    # TensorFlow sorts class folders alphabetically
    mapping.sort(key=lambda x: x[0])

    os.makedirs(ASSETS_DIR, exist_ok=True)
    with open(LABELS_FILE, "w", encoding="utf-8") as f:
        for folder, label in mapping:
            # Normalize hyphen separators to underscores
            normalized = label.replace("-", "_")
            f.write(f"{normalized}\n")

    print(f"[OK] Wrote {len(mapping)} labels to {LABELS_FILE}")

if __name__ == "__main__":
    main()
