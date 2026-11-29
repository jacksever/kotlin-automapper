plugins {
    id("kotlin.automapper")
    id("kotlin.automapper.publish")
    id("kotlin.automapper.validation")
    id("kotlin.automapper.multiplatform")
}

automapper {
    artifact {
        id = "annotation"
        name = "Kotlin AutoMapper Annotation"
        description =
            "Annotations for Kotlin AutoMapper, a KSP-based compile-time object mapper for Kotlin Multiplatform"
    }
}
