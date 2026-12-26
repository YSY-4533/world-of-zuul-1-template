package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/**
 * 验证基础版 back：只回退一次，回退记录来自最近一次成功移动。
 */
class BackCommandTest
{
    private static final String OUTSIDE = "outside the main entrance of the university";
    private static final String THEATER = "in a lecture theater";
    private static final String LAB = "in a computing lab";
    private static final String OFFICE = "in the computing admin office";
    private static final String NO_RECORD = "There is no room to go back to.\n";

    @Test
    void backWithoutPriorMoveReportsNoRecordAndKeepsPlayerOutside()
    {
        GameSession session = new GameSession();

        assertEquals(NO_RECORD, session.submit("back"));
        assertEquals(NO_RECORD, session.submit("back"));
        assertEquals(OUTSIDE, session.getCurrentRoom().getShortDescription());
        assertFalse(session.isChoosingDestination());
        assertFalse(session.isFinished());
    }

    @Test
    void backReturnsToPreviousRoomAndCanOnlyUndoOneMove()
    {
        GameSession session = new GameSession();

        session.submit("go east");
        assertEquals(THEATER, session.getCurrentRoom().getShortDescription());
        session.submit("go west");
        assertEquals(OUTSIDE, session.getCurrentRoom().getShortDescription());
        session.submit("go south");
        assertEquals(LAB, session.getCurrentRoom().getShortDescription());

        String output = session.submit("back");

        assertEquals(OUTSIDE, session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", output);
        // 回退记录已清除，不能再回到更早的 theater
        assertEquals(NO_RECORD, session.submit("back"));
        assertEquals(OUTSIDE, session.getCurrentRoom().getShortDescription());
        assertFalse(session.isFinished());
    }

    @Test
    void laterSuccessfulMoveCreatesANewBackRecord()
    {
        GameSession session = new GameSession();

        session.submit("go east");
        session.submit("back");
        assertEquals(OUTSIDE, session.getCurrentRoom().getShortDescription());

        session.submit("go west");
        assertEquals("in the campus pub", session.getCurrentRoom().getShortDescription());
        String output = session.submit("back");

        assertEquals(OUTSIDE, session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", output);
        assertEquals(NO_RECORD, session.submit("back"));
    }

    @Test
    void failedOrIncompleteGoDoesNotReplaceTheBackRecord()
    {
        GameSession session = new GameSession();

        session.submit("go south");
        session.submit("go east");
        assertEquals(OFFICE, session.getCurrentRoom().getShortDescription());

        assertEquals("There is no door!\n", session.submit("go south"));
        assertEquals("Go where?\n", session.submit("go"));
        assertEquals(OFFICE, session.getCurrentRoom().getShortDescription());

        String output = session.submit("back");
        assertEquals(LAB, session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", output);
        assertEquals(NO_RECORD, session.submit("back"));
    }

    @Test
    void backWithExtraArgumentsIsRejectedAndDoesNotConsumeTheRecord()
    {
        GameSession session = new GameSession();
        session.submit("go east");

        assertEquals("Back what?\n", session.submit("back now"));
        assertEquals("Back what?\n", session.submit("back now please"));
        assertEquals(THEATER, session.getCurrentRoom().getShortDescription());

        String output = session.submit("back");
        assertEquals(OUTSIDE, session.getCurrentRoom().getShortDescription());
        assertEquals(session.getCurrentRoom().getLongDescription() + "\n", output);
    }
}
