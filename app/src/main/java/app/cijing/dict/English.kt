package app.cijing.dict

data class EnglishForm(val lemma: String, val label: String, val forms: String)

object English {
    private val byForm = mutableMapOf<String, MutableList<EnglishForm>>()
    private fun add(form: String, base: String, label: String, display: String) {
        byForm.getOrPut(form) { mutableListOf() }.add(EnglishForm(base, label, display))
    }
    init {
        for (row in """
be is was been being
go goes went gone going
do does did done doing
have has had had having
see sees saw seen seeing
come comes came come coming
take takes took taken taking
get gets got gotten getting
say says said said saying
know knows knew known knowing
make makes made made making
think thinks thought thought thinking
find finds found found finding
run runs ran run running
eat eats ate eaten eating
write writes wrote written writing
read reads read read reading
speak speaks spoke spoken speaking
give gives gave given giving
fly flies flew flown flying
swim swims swam swum swimming
buy buys bought bought buying
drink drinks drank drunk drinking
sleep sleeps slept slept sleeping
teach teaches taught taught teaching
begin begins began begun beginning
leave leaves left left leaving
bring brings brought brought bringing
break breaks broke broken breaking
choose chooses chose chosen choosing
drive drives drove driven driving
fall falls fell fallen falling
feel feels felt felt feeling
forget forgets forgot forgotten forgetting
grow grows grew grown growing
hear hears heard heard hearing
keep keeps kept kept keeping
lose loses lost lost losing
meet meets met met meeting
pay pays paid paid paying
put puts put put putting
ride rides rode ridden riding
sell sells sold sold selling
send sends sent sent sending
sing sings sang sung singing
sit sits sat sat sitting
stand stands stood stood standing
tell tells told told telling
understand understands understood understood understanding
wear wears wore worn wearing
win wins won won winning
work works worked worked working
walk walks walked walked walking
study studies studied studied studying
play plays played played playing
love loves loved loved loving
use uses used used using
""".trim().lines()) {
            val forms = row.split(' ')
            val labels = listOf("原形", "第三人称单数", "过去式", "过去分词", "现在分词")
            for (form in forms.distinct()) {
                val label = forms.indices.filter { forms[it] == form }.joinToString(" / ") { labels[it] }
                add(form, forms.first(), label, forms.joinToString(" · "))
            }
        }
        for (word in listOf("am", "are", "were")) add(word,"be",if (word == "were") "过去式" else "现在时", "be · am/is/are · was/were · been · being")
        for (pair in "child:children man:men woman:women tooth:teeth foot:feet goose:geese mouse:mice person:people ox:oxen leaf:leaves knife:knives life:lives wife:wives book:books dog:dogs cat:cats".split(' ')) {
            val (base, plural) = pair.split(':')
            add(plural, base, "复数", "$base · $plural")
        }
    }
    fun lookup(word: String): List<EnglishForm> = byForm[word].orEmpty()
}
