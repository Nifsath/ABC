import os
import pandas as pd
import numpy as np
import tensorflow as tf
from sklearn.model_selection import train_test_split
from tensorflow.keras import layers, models

# Configuration
CSV_PATH = os.path.abspath("./Dataset/landmarks.csv")
ASSETS_DIR = os.path.abspath("./app/src/main/assets")
DATASET_DIR = os.path.abspath("./Dataset")

def augment_landmarks(X, y, factor=10):
    """Multiplies dataset by factor using random noise, rotation and scale."""
    X_aug, y_aug = [], []
    print(f"Augmenting data ({factor}x)...")
    for i in range(len(X)):
        X_aug.append(X[i])
        y_aug.append(y[i])
        if y[i] == 248: # Don't augment background zeros
            for _ in range(factor - 1):
                X_aug.append(X[i])
                y_aug.append(y[i])
            continue
        for _ in range(factor - 1):
            coords = X[i].copy()
            angle = np.random.uniform(-0.1, 0.1)
            c, s = np.cos(angle), np.sin(angle)
            for j in range(0, 42, 2):
                x, y_val = coords[j], coords[j+1]
                coords[j] = x * c - y_val * s
                coords[j+1] = x * s + y_val * c
            coords *= np.random.uniform(0.95, 1.05) # Scale
            coords += np.random.normal(0, 0.005, size=42) # Noise
            X_aug.append(coords)
            y_aug.append(y[i])
    return np.array(X_aug), np.array(y_aug)

def main():
    if not os.path.exists(CSV_PATH):
        print(f"Error: {CSV_PATH} not found. Run extract_landmarks.py first!")
        return

    print("Loading landmark data...")
    df = pd.read_csv(CSV_PATH)
    X = df.drop('label', axis=1).values
    y = df['label'].values

    # Split data FIRST
    X_train_raw, X_test, y_train_raw, y_test_raw = train_test_split(X, y, test_size=0.2, random_state=42)

    # Augment ONLY training data
    X_train_aug, y_train_aug = augment_landmarks(X_train_raw, y_train_raw, factor=10)

    # Get unique labels and map
    unique_labels = sorted(np.unique(y))
    label_map = {label: i for i, label in enumerate(unique_labels)}
    num_classes = len(unique_labels)

    # Categorical mapping
    y_train = tf.keras.utils.to_categorical(np.array([label_map[l] for l in y_train_aug]), num_classes)
    y_test = tf.keras.utils.to_categorical(np.array([label_map[l] for l in y_test_raw]), num_classes)

    print(f"Dataset: {len(X_train_aug)} augmented training samples, {len(X_test)} test samples.")

    # Simple, stable brain
    model = models.Sequential([
        layers.Input(shape=(42,)),
        layers.Dense(256, activation='relu'),
        layers.BatchNormalization(),
        layers.Dropout(0.3),
        layers.Dense(128, activation='relu'),
        layers.Dense(num_classes, activation='softmax')
    ])

    model.compile(optimizer='adam', loss='categorical_crossentropy', metrics=['accuracy'])

    early_stop = tf.keras.callbacks.EarlyStopping(monitor='val_accuracy', patience=10, restore_best_weights=True)

    print("\nStarting Training...")
    model.fit(X_train_aug, y_train, validation_data=(X_test, y_test), epochs=100, batch_size=32, verbose=1, callbacks=[early_stop])

    # Create labels.txt
    os.makedirs(ASSETS_DIR, exist_ok=True)
    labels_file = os.path.join(ASSETS_DIR, "labels.txt")
    with open(labels_file, "w", encoding="utf-8") as f:
        for label in unique_labels:
            f.write(f"{label}_Sign\n" if label != 248 else "248_Background\n")

    # Convert to TFLite
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    tflite_model = converter.convert()
    with open(os.path.join(ASSETS_DIR, "tlfs23_model.tflite"), "wb") as f:
        f.write(tflite_model)
    print(f"[OK] Saved model to assets.")

if __name__ == "__main__":
    main()
