import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        Phonebook phonebook = new Phonebook();

        // Add demo contacts if empty
        if (phonebook.getAllSorted("asc").isEmpty()) {
            phonebook.addContact("Zoe Anderson", "+91 9876543210", "zoe@galaxy.net");
            phonebook.addContact("Liam Chen", "+91 9876543211", "liam@neon.city");
            phonebook.addContact("Ava Martinez", "+91 9876543212", "ava@starlink.com");
        }

        int port = 3000;
        String staticDir = "public";  // folder containing index.html, style.css, app.js

        PhonebookAPI api = new PhonebookAPI(phonebook, staticDir);
        api.start(port);
    }
}
