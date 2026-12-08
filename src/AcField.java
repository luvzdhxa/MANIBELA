

// ================================================================ PLAYER ACCOUNTS  (Create / Read / Update / Delete + Login / Logout)
//
//  * Every player account is stored on this computer with java.util.prefs (no files or database needed):
//        <package node> / accounts / <username> : user, name, salt, hash, created, prev, last, logins, id
//        <package node> / accounts / <username> / game : all of that player's progress (money, story chapters, upgrades ...)
//  * Passwords are never stored in plain text - only a salted SHA-256 hash.
//  * Each account has its OWN save data, so two players on one computer do not share progress.

/** One text box of the login / register / edit forms. kind: 0 = username, 1 = password, 2 = display name. */
final class AcField {
    final String label;
    final int kind, max;
    final StringBuilder v = new StringBuilder();
    AcField(String label, int kind, int max) { this.label = label; this.kind = kind; this.max = max; }
}
