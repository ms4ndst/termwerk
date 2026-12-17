package ohi.andre.consolelauncher.commands

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CommandRegistryTest {
    private fun sources(dir: String) = File("src/main/java/ohi/andre/consolelauncher/commands/$dir/raw").listFiles()!!
        .map { it.nameWithoutExtension }.toSortedSet()

    private fun names(commands: List<CommandAbstraction>) = commands.map { it.javaClass.simpleName }

    @Test fun everyCommandClassIsRegisteredOnce() {
        assertEquals(sources("main").toList(), names(CommandRegistry.main()).sorted())
        assertEquals(sources("editor").toList(), names(CommandRegistry.editor()).sorted())
    }

    @Test fun everyCommandWorksOnTheOldestSupportedAndroid() {
        assertEquals(CommandRegistry.main().size, CommandGroup(CommandRegistry.main(), 31).commands.size)
    }

    @Test fun commandsAreFoundByExactNameAndSortedByPriority() {
        val group = CommandGroup(CommandRegistry.main(), 35)
        assertEquals("theme", group.getCommandByName("theme")!!.javaClass.simpleName)
        assertNull(group.getCommandByName("Theme"))
        assertNull(group.getCommandByName("them"))
        assertEquals(group.commandNames.sorted(), group.commandNames.toList())
        val priorities = group.commands.map { it.priority() }
        assertEquals(priorities.sortedDescending(), priorities)
    }

    @Test fun parameterLabelsAreUniqueAndResolveToThemselves() {
        CommandRegistry.main().filterIsInstance<ohi.andre.consolelauncher.commands.main.specific.ParamCommand>().forEach { c ->
            val labels = c.params().toList()
            assertEquals(c.javaClass.simpleName, labels.distinct(), labels)
            labels.forEach { label ->
                assertTrue("$label in ${c.javaClass.simpleName}", label.startsWith("-"))
                val param = c.getParam(null, label).value
                assertNotNull("$label in ${c.javaClass.simpleName}", param)
                assertEquals(c.javaClass.simpleName, label, param.label())
            }
        }
    }
}
