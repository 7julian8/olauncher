# olauncher

> A calm, minimalistic home screen.

---

## Table of Contents

- [Project Title & Description](#project-title--description)
- [Key Features & Benefits](#key-features--benefits)
- [Technologies](#technologies)
- [Project Structure](#project-structure)
- [Prerequisites & Dependencies](#prerequisites--dependencies)
- [Installation & Setup Instructions](#installation--setup-instructions)
- [Usage Examples](#usage-examples)
- [Configuration Options](#configurationOptions)
- [Contributing Guidelines](#contributing-guidelines)
- [License Information](#license-information)
- [Acknowledgments](#acknowledgments)

---

## Project Title & Description

**olauncher** is an Android home screen replacement designed to bring peace, focus, and minimalism to your daily smartphone usage. By stripping away distracting app icons, vibrant clutter, and endless notifications from the home screen, **olauncher** helps you reclaim your time and attention.

---

## Key Features & Benefits

- **Minimalist Interface:** Clean, text-based home screen layout that removes visual clutter.
- **Distraction-Free:** Reduces the urge to mindlessly open apps by keeping the interface simple and deliberate.
- **Lightweight & Fast:** Built natively in Java, ensuring optimal performance and minimal battery consumption.
- **Clean Aesthetic:** Designed to promote digital wellbeing and a calm user experience.

---

## Technologies

- **Languages:** Java
- **Platform:** Android

---

## Project Structure

```text
├── AndroidManifest.xml
└── OLauncher-source/
    ├── AndroidManifest.xml
    ├── res/
    │   ├── mipmap-hdpi/
    │   │   └── ic_launcher.png
    │   ├── mipmap-mdpi/
    │   │   └── ic_launcher.png
    │   ├── mipmap-xhdpi/
    │   │   └── ic_launcher.png
    │   ├── mipmap-xxhdpi/
    │   │   └── ic_launcher.png
    │   ├── mipmap-xxxhdpi/
    │   │   └── ic_launcher.png
    │   └── values/
    │       └── styles.xml
    └── src/
        └── com/
            └── minimal/
                └── launcher/
```

---

## Prerequisites & Dependencies

Before you begin, ensure you have the following installed on your development machine:

- **Android Studio** (Latest stable version recommended)
- **Java Development Kit (JDK)** (JDK 8 or higher)
- **Android SDK** (Compatible with the project's target SDK level)

---

## Installation & Setup Instructions

Follow these steps to set up the project locally:

1. **Clone the repository:**
   ```bash
   git clone https://github.com/7julian8/olauncher.git
   ```

2. **Open the project:**
   - Launch **Android Studio**.
   - Select **Open an Existing Project** and navigate to the cloned `olauncher` directory.

3. **Sync Gradle:**
   - Allow Android Studio to import the project and sync all necessary Gradle dependencies.

4. **Build and Run:**
   - Connect an Android device with USB Debugging enabled, or start an Android Virtual Device (AVD).
   - Click the **Run** ▶️ button in Android Studio to build and install the application.

---

## Usage Examples

Once installed on your Android device:

1. Press the **Home** button on your device.
2. Select **olauncher** as your default home screen (launcher) application when prompted by Android.
3. Interact with the clean, text-based interface to quickly search for or launch your installed apps.

---

## Configuration Options

Currently, configuration is handled natively through the application code and Android system settings. Future updates may introduce options for:
- Customizing text alignment and font sizes.
- Setting favorite app shortcuts.
- Toggling dark/light theme modes based on system preferences.

---

## Contributing Guidelines

Contributions are always welcome! If you would like to improve **olauncher**, please follow these steps:

1. Fork the repository (`https://github.com/7julian8/olauncher/fork`).
2. Create your feature branch (`git checkout -b feature/AmazingFeature`).
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`).
4. Push to the branch (`git push origin feature/AmazingFeature`).
5. Open a Pull Request.

Please ensure your code follows standard Java conventions and Android development best practices.

---

## License Information

This project currently does not specify a license. Please contact the repository owner ([7julian8](https://github.com/7julian8)) for licensing inquiries and permissions.

---

## Acknowledgments

- Inspired by the digital wellbeing movement and minimalist design principles.
- Built for Android developers and users seeking a distraction-free mobile experience.
