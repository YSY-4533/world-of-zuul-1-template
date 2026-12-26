package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * 验证 portal 房间的地图连接、传送菜单、编号/名称选择以及取消和退出。
 */
class PortalRoomTest
{
    private static final List<String> DESTINATIONS =
            List.of("outside", "theater", "pub", "lab", "office");

    private static final String MENU = "\nChoose a teleport destination:\n"
            + "  1. outside\n"
            + "  2. theater\n"
            + "  3. pub\n"
            + "  4. lab\n"
            + "  5. office\n"
            + "Enter a number or room name, or type 'back' to return, or 'quit' to quit.\n";

    private static final String INVALID_CHOICE = "Unknown destination. Please choose again.\n" + MENU;

    private static String enterPortal(GameSession session)
    {
        session.submit("go south");
        assertEquals("in a computing lab", session.getCurrentRoom().getShortDescription());
        String output = session.submit("go west");
        assertTrue(session.isChoosingDestination());
        assertEquals("a portal", session.getCurrentRoom().getShortDescription());
        return output;
    }

    @Test
    void mapContainsExpectedExitsAndTeleportDestinations()
    {
        GameSession session = new GameSession();
        Room outside = session.getCurrentRoom();
        Room theater = outside.getExit("east");
        Room pub = outside.getExit("west");
        Room lab = outside.getExit("south");
        Room office = lab.getExit("east");
        Room portal = lab.getExit("west");

        assertAll(
                () -> assertEquals("outside the main entrance of the university", outside.getShortDescription()),
                () -> assertEquals("in a lecture theater", theater.getShortDescription()),
                () -> assertEquals("in the campus pub", pub.getShortDescription()),
                () -> assertEquals("in a computing lab", lab.getShortDescription()),
                () -> assertEquals("in the computing admin office", office.getShortDescription()),
                () -> assertEquals("a portal", portal.getShortDescription()),
                () -> assertSame(outside, theater.getExit("west")),
                () -> assertSame(outside, pub.getExit("east")),
                () -> assertSame(outside, lab.getExit("north")),
                () -> assertSame(lab, office.getExit("west")),
                () -> assertSame(portal, lab.getExit("west")),
                () -> assertNull(outside.getExit("north")),
                () -> assertTrue(portal.getExitDirections().isEmpty())
        );

        Set<String> outsideExits = outside.getExitDirections();
        assertEquals(Set.of("east", "south", "west"), outsideExits);
        assertThrows(UnsupportedOperationException.class, () -> outsideExits.add("north"));

        assertEquals(DESTINATIONS, session.getTeleportDestinations());
        List<String> copy = session.getTeleportDestinations();
        copy.add("portal");
        assertEquals(DESTINATIONS, session.getTeleportDestinations());
    }

    @Test
    void enteringPortalShowsMenuAndTreatsNormalCommandsAsDestinationInput()
    {
        GameSession session = new GameSession();

        String output = enterPortal(session);

        assertEquals("You are a portal.\nExits:\n" + MENU, output);
        assertFalse(session.isFinished());

        // 选择目的地期间，原本的 help 命令被当作无效目的地，不会退出选择状态
        assertEquals(INVALID_CHOICE, session.submit("help"));
        assertTrue(session.isChoosingDestination());
        assertEquals("a portal", session.getCurrentRoom().getShortDescription());
    }

    static Stream<Arguments> validChoices()
    {
        return Stream.of(
                Arguments.of("1", "outside the main entrance of the university"),
                Arguments.of("2", "in a lecture theater"),
                Arguments.of("3", "in the campus pub"),
                Arguments.of("4", "in a computing lab"),
                Arguments.of("5", "in the computing admin office"),
                Arguments.of("  ThEaTeR  ", "in a lecture theater"),
                Arguments.of("\tPUB\n", "in the campus pub"),
                Arguments.of("Office", "in the computing admin office")
        );
    }

    @ParameterizedTest(name = "[{index}] choice = \"{0}\"")
    @MethodSource("validChoices")
    void numberedOrNamedChoiceTeleportsToSelectedRoom(String input, String expectedDescription)
    {
        GameSession session = new GameSession();
        enterPortal(session);

        String output = session.submit(input);

        assertEquals(expectedDescription, session.getCurrentRoom().getShortDescription());
        assertEquals("You teleport through the portal.\n"
                + session.getCurrentRoom().getLongDescription() + "\n", output);
        assertFalse(session.isChoosingDestination());
        assertFalse(session.isFinished());
    }

    @Test
    void invalidChoicesKeepPlayerInPortalAndShowMenuAgain()
    {
        GameSession session = new GameSession();
        enterPortal(session);

        List<String> invalidInputs = Arrays.asList(
                null, "", "   ", "0", "6", "-1", "1.0", "abc", "portal",
                "outside extra", "back extra", "quit now");
        for (String input : invalidInputs) {
            assertEquals(INVALID_CHOICE, session.submit(input), "输入应为无效选择：" + input);
            assertTrue(session.isChoosingDestination(), "输入应为无效选择：" + input);
            assertFalse(session.isFinished(), "输入应为无效选择：" + input);
            assertEquals("a portal", session.getCurrentRoom().getShortDescription());
        }

        // 无效输入之后仍可正常选择
        session.submit("office");
        assertEquals("in the computing admin office", session.getCurrentRoom().getShortDescription());
        assertFalse(session.isChoosingDestination());
    }

    @Test
    void backCancelsTeleportAndReturnsToLabOnce()
    {
        GameSession session = new GameSession();
        enterPortal(session);

        String output = session.submit("  BaCk  ");

        assertEquals("in a computing lab", session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", output);
        assertFalse(session.isChoosingDestination());
        assertFalse(session.isFinished());
        // 取消传送使用并清除了回退记录，不能再用 back 回到更早的 outside
        assertEquals("There is no room to go back to.\n", session.submit("back"));
        assertEquals("in a computing lab", session.getCurrentRoom().getShortDescription());
    }

    @Test
    void quitInPortalEndsGameAndIgnoresFurtherInput()
    {
        GameSession session = new GameSession();
        enterPortal(session);

        assertEquals("", session.submit("  QuIt  "));

        assertTrue(session.isFinished());
        assertFalse(session.isChoosingDestination());
        assertEquals("a portal", session.getCurrentRoom().getShortDescription());
        assertEquals("", session.submit("1"));
        assertEquals("", session.submit("help"));
        assertTrue(session.isFinished());
        assertFalse(session.isChoosingDestination());
    }

    @Test
    void teleportToAnotherRoomKeepsRecordForOneBackToLab()
    {
        GameSession session = new GameSession();
        enterPortal(session);

        String teleportOutput = session.submit("office");
        assertEquals("in the computing admin office", session.getCurrentRoom().getShortDescription());
        assertEquals("You teleport through the portal.\n"
                + session.getCurrentRoom().getLongDescription() + "\n", teleportOutput);
        assertFalse(session.isChoosingDestination());

        String backOutput = session.submit("back");
        assertEquals("in a computing lab", session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", backOutput);
        assertEquals("There is no room to go back to.\n", session.submit("back"));
    }

    @Test
    void teleportDirectlyToPreviousRoomClearsBackRecord()
    {
        GameSession session = new GameSession();
        enterPortal(session);

        session.submit("4");

        assertEquals("in a computing lab", session.getCurrentRoom().getShortDescription());
        assertFalse(session.isChoosingDestination());
        assertEquals("There is no room to go back to.\n", session.submit("back"));
        assertEquals("in a computing lab", session.getCurrentRoom().getShortDescription());
    }
}
