import os
import cv2
import shutil
import random

RAW_DATA_DIR = os.path.abspath("./RawDataset")
DATASET_DIR = os.path.abspath("./Dataset")
TRAIN_DIR = os.path.join(DATASET_DIR, "train")
TEST_DIR = os.path.join(DATASET_DIR, "test")

TRAIN_SPLIT = 0.8 # 80% for training, 20% for testing
MAX_IMAGES_PER_CLASS = 100 # Use 100 images per class for CPU-friendly training

def main():
    print(f"Checking Raw Dataset directory: {RAW_DATA_DIR}")
    if not os.path.exists(RAW_DATA_DIR):
        print(f"Error: {RAW_DATA_DIR} does not exist!")
        return

    # Clean existing dataset
    if os.path.exists(DATASET_DIR):
        shutil.rmtree(DATASET_DIR)

    os.makedirs(TRAIN_DIR, exist_ok=True)
    os.makedirs(TEST_DIR, exist_ok=True)

    # Get all numbered folders and the Background folder
    folders = [f for f in os.listdir(RAW_DATA_DIR) if f.isdigit() or f.lower() == 'background']

    # Sort: numbers first, then 'background'
    def folder_key(f):
        if f.isdigit():
            return (0, int(f))
        return (1, 0)

    folders.sort(key=folder_key)

    print(f"Found {len(folders)} class folders in RawDataset.")
    
    mapping = []
    
    for folder in folders:
        folder_path = os.path.join(RAW_DATA_DIR, folder)
        
        if folder.isdigit():
            folder_num = int(folder)
            target_folder_name = f"c_{folder_num:03d}_{folder}"
        else:
            # For background, use a high number to avoid overlap with letters (1-247)
            target_folder_name = "c_248_Background"

        mapping.append((target_folder_name, folder))

        train_class_dir = os.path.join(TRAIN_DIR, target_folder_name)
        test_class_dir = os.path.join(TEST_DIR, target_folder_name)
        os.makedirs(train_class_dir, exist_ok=True)
        os.makedirs(test_class_dir, exist_ok=True)

        images = [f for f in os.listdir(folder_path) if f.lower().endswith(('.jpg', '.jpeg', '.png'))]
        random.shuffle(images)

        # Limit images to MAX_IMAGES_PER_CLASS
        subset = images[:MAX_IMAGES_PER_CLASS]
        split_idx = int(len(subset) * TRAIN_SPLIT)

        train_imgs = subset[:split_idx]
        test_imgs = subset[split_idx:]

        # Process and copy images
        for i, img_name in enumerate(train_imgs):
            src = os.path.join(folder_path, img_name)
            dst = os.path.join(train_class_dir, f"img_{i}.jpg")
            process_and_copy(src, dst)

        for i, img_name in enumerate(test_imgs):
            src = os.path.join(folder_path, img_name)
            dst = os.path.join(test_class_dir, f"img_{i}.jpg")
            process_and_copy(src, dst)

        print(f"Processed Folder {folder}: {len(train_imgs)} train, {len(test_imgs)} test images.")

    # Save mapping file
    map_file = os.path.join(DATASET_DIR, "class_mapping.txt")
    with open(map_file, "w", encoding="utf-8") as f:
        for folder_name, orig_label in mapping:
            f.write(f"{folder_name}\t{orig_label}\n")

    print(f"\n[OK] Data preparation complete!")

def process_and_copy(src, dst):
    """Resizes and normalizes image for consistency."""
    img = cv2.imread(src)
    if img is not None:
        resized = cv2.resize(img, (224, 224))
        cv2.imwrite(dst, resized)

if __name__ == "__main__":
    main()

if __name__ == "__main__":
    main()
