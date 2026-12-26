package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 验证命令分派改进：输入先由 Parser 解析，再按命令词分派到对应处理逻辑。
 */
class CommandDispatchTest
{
    private static final String HELP_TEXT = "You are lost. You are alone. You wander\n"
            + "around at the university.\n\n"
            + "Your command words are:\n"
            + "go  quit  help  back  \n";

    @Test
    void helpDispatchesToHelpHandler()
    {
        GameSession session = new GameSession();

        String output = session.submit("help");

        assertEquals(HELP_TEXT, output);
        // help 只读取不带参数的帮助文本；额外的词不会改变命令分派结果
        assertEquals(HELP_TEXT, session.submit("  help   with   ignored   extras"));
        assertEquals("outside the main entrance of the university",
                session.getCurrentRoom().getShortDescription());
        assertFalse(session.isChoosingDestination());
        assertFalse(session.isFinished());
    }

    @Test
    void helpTextListsTheRegisteredCommandsInOrder()
    {
        CommandWords words = new CommandWords();

        for (String command : List.of("go", "quit", "help", "back")) {
            assertTrue(words.isCommand(command), command);
        }
        assertFalse(words.isCommand(null));
        assertFalse(words.isCommand("HELP"));
        assertFalse(words.isCommand("backward"));
        assertEquals("go  quit  help  back  ", words.getCommandList());
        assertTrue(HELP_TEXT.contains(words.getCommandList()));
    }

    @Test
    void goDispatchesToMovementHandler()
    {
        GameSession session = new GameSession();

        String output = session.submit("  go   east   ignored   trailing   words");

        assertEquals("in a lecture theater", session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", output);

        // go 缺少方向或方向不存在时，只给出提示，不改变位置
        assertEquals("Go where?\n", session.submit("go"));
        assertEquals("in a lecture theater", session.getCurrentRoom().getShortDescription());
        assertEquals("There is no door!\n", session.submit("go north"));
        assertEquals("in a lecture theater", session.getCurrentRoom().getShortDescription());

        String backOutside = session.submit("go west");
        assertEquals("outside the main entrance of the university",
                session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", backOutside);
    }

    @Test
    void backDispatchesToBackHandler()
    {
        GameSession session = new GameSession();

        assertEquals("There is no room to go back to.\n", session.submit("back"));
        session.submit("go east");
        String output = session.submit("back");

        assertEquals("outside the main entrance of the university",
                session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", output);
    }

    @Test
    void quitRequiresNoArgumentsAndStopsFurtherDispatch()
    {
        GameSession session = new GameSession();

        assertEquals("Quit what?\n", session.submit("quit now"));
        assertEquals("Quit what?\n", session.submit("quit now with more words"));
        assertFalse(session.isFinished());

        assertEquals("", session.submit("  quit  "));
        assertTrue(session.isFinished());
        assertFalse(session.isChoosingDestination());
        // 游戏结束后，后续命令和空输入都被忽略
        assertEquals("", session.submit("help"));
        assertEquals("", session.submit("go east"));
        assertEquals("", session.submit(null));
        assertTrue(session.isFinished());
        assertEquals("Thank you for playing.  Good bye.\n", GameSession.GOODBYE_MESSAGE);
    }

    @Test
    void unknownCommandsAreRejectedWithoutChangingState()
    {
        GameSession session = new GameSession();

        for (String input : Arrays.asList(null, "", "   ", "walk east", "HELP", "Go east", "Back")) {
            assertEquals("I don't know what you mean...\n", session.submit(input),
                    "输入应为未知命令：" + input);
            assertEquals("outside the main entrance of the university",
                    session.getCurrentRoom().getShortDescription());
            assertFalse(session.isFinished());
            assertFalse(session.isChoosingDestination());
        }
    }

    @Test
    void parserExtractsCommandWordAndOnlyOneOptionalArgument()
    {
        Command go = Parser.parseCommand("  go   EAST  ignored words");
        assertFalse(go.isUnknown());
        assertEquals("go", go.getCommandWord());
        assertTrue(go.hasSecondWord());
        assertEquals("EAST", go.getSecondWord());

        Command back = Parser.parseCommand(" \tback\n");
        assertFalse(back.isUnknown());
        assertEquals("back", back.getCommandWord());
        assertFalse(back.hasSecondWord());
        assertNull(back.getSecondWord());

        Command quit = Parser.parseCommand("quit now please");
        assertEquals("quit", quit.getCommandWord());
        assertEquals("now", quit.getSecondWord());

        Command unknownWithArgument = Parser.parseCommand("dance waltz");
        assertTrue(unknownWithArgument.isUnknown());
        assertNull(unknownWithArgument.getCommandWord());
        assertTrue(unknownWithArgument.hasSecondWord());
        assertEquals("waltz", unknownWithArgument.getSecondWord());

        for (String input : Arrays.asList(null, "", "   ")) {
            Command empty = Parser.parseCommand(input);
            assertTrue(empty.isUnknown());
            assertNull(empty.getCommandWord());
            assertFalse(empty.hasSecondWord());
        }
    }
}
