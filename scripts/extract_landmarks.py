import os
import cv2
import mediapipe as mp
import pandas as pd
import numpy as np

# Configuration
RAW_DATA_DIR = os.path.abspath("./RawDataset")
OUTPUT_CSV = os.path.abspath("./Dataset/landmarks.csv")

# Initialize MediaPipe Hands
mp_hands = mp.solutions.hands
hands = mp_hands.Hands(static_image_mode=True, max_num_hands=1, min_detection_confidence=0.5)

def extract_landmarks_from_image(image_path):
    image = cv2.imread(image_path)
    if image is None:
        return None

    # Convert BGR to RGB
    image_rgb = cv2.cvtColor(image, cv2.COLOR_BGR2RGB)
    results = hands.process(image_rgb)

    if not results.multi_hand_landmarks:
        return None

    # Get the first hand found
    landmarks = results.multi_hand_landmarks[0]

    # Flatten landmarks
    raw_coords = []
    for lm in landmarks.landmark:
        raw_coords.extend([lm.x, lm.y])

    # --- STABLE NORMALIZATION (Wrist-centered + Rotation + Scale) ---
    # 1. Wrist Centering
    wrist_x, wrist_y = raw_coords[0], raw_coords[1]
    temp_coords = []
    for i in range(0, len(raw_coords), 2):
        temp_coords.append(raw_coords[i] - wrist_x)
        temp_coords.append(raw_coords[i+1] - wrist_y)

    # 2. Rotation Normalization (Make hand point UP)
    # Vector from wrist (0) to middle finger MCP (9)
    m_x, m_y = temp_coords[18], temp_coords[19]
    angle = np.arctan2(m_y, m_x)
    correction = -np.pi/2 - angle
    c, s = np.cos(correction), np.sin(correction)

    rotated_coords = []
    max_val = 1e-6
    for i in range(0, 42, 2):
        rx = temp_coords[i] * c - temp_coords[i+1] * s
        ry = temp_coords[i] * s + temp_coords[i+1] * c
        rotated_coords.extend([rx, ry])
        max_val = max(max_val, max(abs(rx), abs(ry)))

    # 3. Scaling
    normalized_coords = [rc / max_val for rc in rotated_coords]

    return normalized_coords

def main():
    if not os.path.exists(RAW_DATA_DIR):
        print(f"Error: {RAW_DATA_DIR} not found.")
        return

    all_data = []
    folders = [f for f in os.listdir(RAW_DATA_DIR) if f.isdigit() or f.lower() == 'background']
    folders.sort(key=lambda x: int(x) if x.isdigit() else 999)

    print(f"Starting landmark extraction for {len(folders)} classes...")

    for folder in folders:
        folder_path = os.path.join(RAW_DATA_DIR, folder)
        label = int(folder) if folder.isdigit() else 248 # 248 for Background
        print(f"Processing class {label} ({folder})...")

        if folder.lower() == 'background':
            # 100 samples of all zeros for background
            for _ in range(100):
                all_data.append([0.0] * 42 + [label])
            print("  --> Added 100 empty samples for Background.")
            continue

        images = [f for f in os.listdir(folder_path) if f.lower().endswith(('.jpg', '.jpeg', '.png'))]
        success_count = 0
        for img_name in images:
            img_path = os.path.join(folder_path, img_name)
            landmarks = extract_landmarks_from_image(img_path)
            if landmarks:
                all_data.append(landmarks + [label])
                success_count += 1
        print(f"  --> Found hand in {success_count}/{len(images)} images.")

    # Create CSV Header (42 features + label)
    columns = []
    for i in range(1, 22):
        columns.extend([f'x{i}', f'y{i}'])
    columns.append('label')

    df = pd.DataFrame(all_data, columns=columns)
    os.makedirs(os.path.dirname(OUTPUT_CSV), exist_ok=True)
    df.to_csv(OUTPUT_CSV, index=False)

    print(f"\n[OK] Landmark extraction complete! Saved to: {OUTPUT_CSV}")
    print(f"Total valid samples: {len(all_data)}")

if __name__ == "__main__":
    main()
