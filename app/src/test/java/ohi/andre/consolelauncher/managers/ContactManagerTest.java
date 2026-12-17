package ohi.andre.consolelauncher.managers;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class ContactManagerTest {

    private static ContactManager.Row row(long id, String name, String number, boolean isDefault) {
        return new ContactManager.Row(id, name, number, isDefault);
    }

    @Test
    public void theLastContactKeepsAllItsNumbers() {
        List<ContactManager.Contact> contacts = ContactManager.group(Arrays.asList(
                row(1, "Bo", "111", false), row(2, "Ada", "222", false), row(2, "Ada", "333", true)));

        assertEquals(2, contacts.size());
        assertEquals("Ada", contacts.get(0).name);
        assertEquals(Arrays.asList("222", "333"), contacts.get(0).numbers);
        assertEquals(1, contacts.get(0).getSelectedNumber());
        assertEquals(Arrays.asList("111"), contacts.get(1).numbers);
    }

    @Test
    public void theSameNumberIsThereOnceAndNamesakesStayApart() {
        List<ContactManager.Contact> contacts = ContactManager.group(Arrays.asList(
                row(1, "Ada", "070 123", false), row(2, "Ada", "999", false), row(1, "Ada", "070123", false)));

        assertEquals(2, contacts.size());
        assertEquals(Arrays.asList("070 123"), contacts.get(0).numbers);
    }

    @Test
    public void noNameOrNumberDoesNoHarm() {
        List<ContactManager.Contact> contacts = ContactManager.group(Arrays.asList(
                row(1, null, "123", false), row(2, "Eve", null, false), row(3, "", "5", false)));

        assertEquals(2, contacts.size());
        assertEquals("123", contacts.get(1).name);
    }
}
