object AppConfig {
    const val compileSdkVersion = 37
    const val targetSdkVersion = compileSdkVersion
    const val minSdkVersion = 24
    const val ndkVersion = "28.0.13004108"

    // Must never go below 41 (melonDS 2.0.1), otherwise settings migrations would run again
    const val versionCode = 42
    const val versionName = "0.2.0"
}