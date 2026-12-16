package ohi.andre.consolelauncher.commands

import ohi.andre.consolelauncher.commands.main.MainPack
import ohi.andre.consolelauncher.commands.main.Param
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** What the prompt does with a typed line, before any command runs. */
class CommandParsingTest {
    private val group = CommandGroup(CommandRegistry.main(), 35)
    private val pack = MainPack(null, group)

    private fun parse(line: String): Command? = CommandTuils.parse(line, pack)
    private fun param(c: Command?) = (c!!.mArgs[0] as Param).label()

    @Test fun unknownWordsAreNotCommands() {
        assertNull(parse("firefox"))
        assertNull(parse("ls -la"))
        assertNull(parse("./run.sh"))
    }

    @Test fun paramsWorkWithAndWithoutTheDash() {
        assertEquals("-list", param(parse("theme -list")))
        assertEquals("-list", param(parse("theme list")))
        assertEquals("-list", param(parse("theme  LIST")))
    }

    @Test fun unknownParamIsReported() {
        val c = parse("theme nonsense")!!
        assertEquals(0, c.indexNotFound)
        assertEquals("nonsense", c.mArgs[0])
    }

    @Test fun plainTextKeepsItsSpaces() {
        val c = parse("theme set Rosé Pine Moon")!!
        assertEquals("-set", param(c))
        assertEquals("Rosé Pine Moon", c.mArgs[1])
        assertEquals(2, c.nArgs)
    }

    @Test fun missingArgumentsAreCounted() {
        val c = parse("theme set")!!
        assertEquals(1, c.nArgs)
        assertEquals(CommandAbstraction.PLAIN_TEXT, c.nextArg())
    }

    @Test fun configEntryThenValue() {
        val c = parse("config set input_color #ff0000")!!
        assertEquals("-set", param(c))
        assertEquals("input_color", (c.mArgs[1] as ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave).label())
        assertEquals("#ff0000", c.mArgs[2])
    }

    @Test fun unknownConfigEntryPointsAtTheArgument() {
        assertEquals(1, parse("config set no_such_option 1")!!.indexNotFound)
    }

    @Test fun commandsWithoutArguments() {
        val c = parse("clear")
        assertNotNull(c)
        assertEquals(0, c!!.nArgs)
    }
}
