-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*

-keepclassmembers class ru.checktheplants.leika.data.network.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
