import java.awt.*;
import java.util.ArrayList;
import java.util.List;

class Shed { boolean left, hidden, waitReq, waitDone; double y, blockUntil; int kind; Color roof; Waiting waiter; List<Waiting> people = new ArrayList<>(); }
