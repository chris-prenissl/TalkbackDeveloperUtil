val keystore = File(gradle.startParameter.projectProperties.getValue("developerTalkbackKeystore"))

allprojects {
    pluginManager.withPlugin("com.android.application") {
        extensions.getByName("android").withGroovyBuilder {
            "signingConfigs" {
                "debug" {
                    setProperty("storeFile", keystore)
                    setProperty("storePassword", "android")
                    setProperty("keyAlias", "androiddebugkey")
                    setProperty("keyPassword", "android")
                }
            }
        }
    }
}
