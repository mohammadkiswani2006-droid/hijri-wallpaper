package app.hijriwallpaper

import java.time.LocalDate

class Hadith(val text: String, val source: String)

/** Short, well-known hadiths from the two Sahihs, one a day. */
object Hadiths {
    private const val BOTH = "متفق عليه"
    private const val BUKHARI = "رواه البخاري"
    private const val MUSLIM = "رواه مسلم"

    val all = listOf(
        Hadith("إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى", BOTH),
        Hadith("الدين النصيحة", MUSLIM),
        Hadith("من كان يؤمن بالله واليوم الآخر فليقل خيرًا أو ليصمت", BOTH),
        Hadith("لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه", BOTH),
        Hadith("المسلم من سلم المسلمون من لسانه ويده", BOTH),
        Hadith("ليس الشديد بالصرعة، إنما الشديد الذي يملك نفسه عند الغضب", BOTH),
        Hadith("خيركم من تعلم القرآن وعلمه", BUKHARI),
        Hadith("الطهور شطر الإيمان", MUSLIM),
        Hadith("يسروا ولا تعسروا، وبشروا ولا تنفروا", BOTH),
        Hadith("من لا يرحم لا يرحم", BOTH),
        Hadith("الكلمة الطيبة صدقة", BOTH),
        Hadith("كل معروف صدقة", BOTH),
        Hadith("لا تحقرن من المعروف شيئًا، ولو أن تلقى أخاك بوجه طلق", MUSLIM),
        Hadith("أحب الأعمال إلى الله أدومها وإن قل", BOTH),
        Hadith("المؤمن للمؤمن كالبنيان يشد بعضه بعضًا", BOTH),
        Hadith("من سلك طريقًا يلتمس فيه علمًا سهل الله له به طريقًا إلى الجنة", MUSLIM),
        Hadith("نعمتان مغبون فيهما كثير من الناس: الصحة والفراغ", BUKHARI),
        Hadith("كن في الدنيا كأنك غريب أو عابر سبيل", BUKHARI),
        Hadith("إن الله جميل يحب الجمال", MUSLIM),
        Hadith("إن الله لا ينظر إلى صوركم وأموالكم، ولكن ينظر إلى قلوبكم وأعمالكم", MUSLIM),
        Hadith("من دل على خير فله مثل أجر فاعله", MUSLIM),
        Hadith("ما نقصت صدقة من مال", MUSLIM),
        Hadith(
            "كلمتان خفيفتان على اللسان، ثقيلتان في الميزان، حبيبتان إلى الرحمن: " +
                "سبحان الله وبحمده، سبحان الله العظيم",
            BOTH,
        ),
        Hadith("اتقوا النار ولو بشق تمرة", BOTH),
        Hadith("الحياء لا يأتي إلا بخير", BOTH),
        Hadith("إن الله رفيق يحب الرفق في الأمر كله", BOTH),
        Hadith("المرء مع من أحب", BOTH),
        Hadith("من غشنا فليس منا", MUSLIM),
        Hadith("أقرب ما يكون العبد من ربه وهو ساجد، فأكثروا الدعاء", MUSLIM),
        Hadith("إن الصدق يهدي إلى البر، وإن البر يهدي إلى الجنة", BOTH),
    )

    fun of(date: LocalDate): Hadith = all[Math.floorMod(date.toEpochDay(), all.size.toLong()).toInt()]
}
