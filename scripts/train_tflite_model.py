import os
import tensorflow as tf
from tensorflow.keras import layers, models

DATASET_DIR = os.path.abspath("./Dataset")
TRAIN_DIR = os.path.join(DATASET_DIR, "train")
TEST_DIR = os.path.join(DATASET_DIR, "test")
ASSETS_DIR = os.path.abspath("./app/src/main/assets")

IMG_SIZE = (224, 224)
BATCH_SIZE = 16 # Optimized for CPU
EPOCHS = 30    # More epochs for better convergence
LEARNING_RATE = 2e-4 # Slightly higher start, will be reduced by callback

def main():
    if not os.path.exists(TRAIN_DIR) or not os.path.exists(TEST_DIR):
        print("Error: Dataset directory not found. Run generate_augmented_dataset.py first!")
        return

    os.makedirs(ASSETS_DIR, exist_ok=True)

    print("Loading Training and Testing Datasets...")
    train_ds = tf.keras.utils.image_dataset_from_directory(
        TRAIN_DIR,
        image_size=IMG_SIZE,
        batch_size=BATCH_SIZE,
        label_mode='categorical',
        shuffle=True
    )

    test_ds = tf.keras.utils.image_dataset_from_directory(
        TEST_DIR,
        image_size=IMG_SIZE,
        batch_size=BATCH_SIZE,
        label_mode='categorical',
        shuffle=False
    )

    folder_names = train_ds.class_names # Get names before mapping

    # Note: We removed the / 255.0 normalization here because
    # we added the Lambda layer inside the model for better TFLite compatibility.
    num_classes = len(folder_names)
    print(f"Total Sign Classes: {num_classes}")

    # Load mapping if available
    mapping_dict = {}
    map_file = os.path.join(DATASET_DIR, "class_mapping.txt")
    if os.path.exists(map_file):
        with open(map_file, "r", encoding="utf-8") as f:
            for line in f:
                parts = line.strip().split("\t")
                if len(parts) == 2:
                    mapping_dict[parts[0]] = parts[1]

    # Write labels.txt for Android app
    labels_file_path = os.path.join(ASSETS_DIR, "labels.txt")
    with open(labels_file_path, "w", encoding="utf-8") as f:
        for folder in folder_names:
            display_label = mapping_dict.get(folder, folder)
            f.write(f"{display_label}\n")
    print(f"[OK] Created labels.txt with {num_classes} classes at: {labels_file_path}")

    # Build MobileNetV3 model
    print("\nBuilding MobileNetV3 model...")
    base_model = tf.keras.applications.MobileNetV3Small(
        input_shape=(224, 224, 3),
        include_top=False,
        weights='imagenet'
    )

    # Unfreeze the base model
    base_model.trainable = True

    # Data Augmentation Layer (helps AI focus on the hand by moving/scaling the image)
    data_augmentation = tf.keras.Sequential([
        layers.RandomRotation(0.05), # Slight rotation
        layers.RandomZoom(0.15),    # Zoom in more (helps with small hands)
        layers.RandomTranslation(0.1, 0.1),
        layers.RandomContrast(0.1),
    ])

    model = models.Sequential([
        layers.Input(shape=(224, 224, 3)),
        data_augmentation, # Helps prevent overfitting to background
        # Standard MobileNetV3 preprocessing: scales to [-1, 1]
        layers.Lambda(lambda x: (x / 127.5) - 1.0),
        base_model,
        layers.GlobalAveragePooling2D(),
        layers.Dropout(0.4), # Increased dropout to prevent overfitting
        layers.Dense(num_classes, activation='softmax')
    ])

    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=LEARNING_RATE),
        loss='categorical_crossentropy',
        metrics=['accuracy']
    )

    model.summary()

    # Callbacks to manage training on CPU
    # 1. Early stopping if val_loss stops improving
    early_stop = tf.keras.callbacks.EarlyStopping(
        monitor='val_loss',
        patience=5,
        restore_best_weights=True
    )
    # 2. Reduce learning rate if training stalls
    reduce_lr = tf.keras.callbacks.ReduceLROnPlateau(
        monitor='val_loss',
        factor=0.2,
        patience=2,
        min_lr=1e-6
    )

    print("\nStarting Model Training...")
    history = model.fit(
        train_ds,
        validation_data=test_ds,
        epochs=EPOCHS,
        callbacks=[early_stop, reduce_lr]
    )

    print("\nConverting model to TensorFlow Lite (.tflite)...")
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    tflite_model = converter.convert()

    tflite_model_path = os.path.join(ASSETS_DIR, "tlfs23_model.tflite")
    with open(tflite_model_path, "wb") as f:
        f.write(tflite_model)

    print(f"[OK] TFLite Model exported successfully to: {tflite_model_path}")

if __name__ == "__main__":
    main()
