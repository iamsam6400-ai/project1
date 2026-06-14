import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/*
 * Card Shuffler and Dealer
 * DSA Project — Java Collections Framework
 *
 * Everything lives in this one file. Java allows multiple classes in a single
 * file as long as only one of them is public (which is Main, the entry point).
 *
 * Classes in this file:
 *   Card              — a single playing card (suit + rank)
 *   Deck              — the 52-card deck with shuffle, deal, search, sort
 *   Player            — holds a hand, can total it up iteratively or recursively
 *   Dealer            — hands out cards and figures out who won
 *   ComplexityAnalyzer — prints the Big-O table and live benchmarks
 *   Main              — entry point and menu loop
 *
 * To run:
 *   javac CardShufflerDealer.java
 *   java Main
 */


// =============================================================================
// CARD
// A single playing card. Nothing fancy — just a suit, a rank, and a way to
// print it nicely.
// =============================================================================

class Card {

    enum Suit {
        HEARTS("♥"), DIAMONDS("♦"), CLUBS("♣"), SPADES("♠");

        private final String symbol;
        Suit(String symbol) { this.symbol = symbol; }
        public String getSymbol() { return symbol; }
    }

    enum Rank {
        TWO("2", 2), THREE("3", 3), FOUR("4", 4), FIVE("5", 5),
        SIX("6", 6), SEVEN("7", 7), EIGHT("8", 8), NINE("9", 9),
        TEN("10", 10), JACK("J", 11), QUEEN("Q", 12), KING("K", 13), ACE("A", 14);

        private final String symbol;
        private final int value;
        Rank(String symbol, int value) { this.symbol = symbol; this.value = value; }
        public String getSymbol() { return symbol; }
        public int getValue()     { return value; }
    }

    private final Suit suit;
    private final Rank rank;

    Card(Suit suit, Rank rank) {
        this.suit = suit;
        this.rank = rank;
    }

    public Suit getSuit()  { return suit; }
    public Rank getRank()  { return rank; }
    public int  getValue() { return rank.getValue(); }

    // Red for hearts/diamonds, default colour for clubs/spades — makes the output
    // much easier to read at a glance, just like a real deck.
    @Override
    public String toString() {
        boolean isRed = (suit == Suit.HEARTS || suit == Suit.DIAMONDS);
        String colour = isRed ? "\u001B[31m" : "\u001B[0m";
        return colour + "[" + rank.getSymbol() + suit.getSymbol() + "]" + "\u001B[0m";
    }
}


// =============================================================================
// DECK
// The deck is the heart of this whole project. Under the hood it's just an
// ArrayList<Card>, but that choice matters — we need O(1) access by index
// and fast removal from the "top" (which we model as the end of the list).
//
// Why ArrayList and not LinkedList?
//   - Dealing = remove last element — O(1) for both, but ArrayList wins on
//     cache locality for traversal and search.
//   - We never insert in the middle, so ArrayList's only weakness doesn't apply.
// =============================================================================

class Deck {

    private final ArrayList<Card> cards;
    private final Random rng;

    Deck() {
        cards = new ArrayList<>(52); // pre-size to 52 so no resizing ever happens
        rng   = new Random();
        buildDeck();
    }

    // Loops through every suit × every rank and adds one card each.
    // Simple O(n) build — n is always 52 for a standard deck.
    private void buildDeck() {
        cards.clear();
        for (Card.Suit suit : Card.Suit.values()) {
            for (Card.Rank rank : Card.Rank.values()) {
                cards.add(new Card(suit, rank));
            }
        }
    }

    // Throws away whatever state the deck is in and starts fresh.
    public void reset() {
        buildDeck();
        System.out.println("Deck reset — all 52 cards back in play.");
    }

    /*
     * Fisher-Yates shuffle — the right way to shuffle.
     *
     * The idea: walk backward through the list, and for each position i swap
     * it with a random position j where j <= i. Every permutation ends up
     * equally likely. Runs in O(n), in-place, no extra memory needed.
     *
     * (The naive approach of picking two random positions and swapping looks
     * simpler but produces a biased result — some arrangements come up more
     * often than others. Fisher-Yates avoids that.)
     */
    public void shuffle() {
        int n = cards.size();
        for (int i = n - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1); // j is in range [0, i] inclusive
            Collections.swap(cards, i, j);
        }
        System.out.println("Deck shuffled (" + n + " cards).");
    }

    /*
     * "Deal from the top" — takes the last card in the list and removes it.
     * Removing the last element of an ArrayList is O(1), which is why we
     * treat the end as the top rather than the front (front removal is O(n)).
     */
    public Card dealCard() {
        if (cards.isEmpty()) return null;
        return cards.remove(cards.size() - 1);
    }

    /*
     * Linear search — walks through the deck one card at a time until it
     * finds a match. Best case O(1) if it's the first card, worst case O(n)
     * if it's the last (or not there at all). For 52 cards that's fine.
     *
     * Returns the index of the card, or -1 if it's not in the deck
     * (probably because it was already dealt to someone).
     */
    public int linearSearch(Card.Suit suit, Card.Rank rank) {
        for (int i = 0; i < cards.size(); i++) {
            Card c = cards.get(i);
            if (c.getSuit() == suit && c.getRank() == rank) {
                return i;
            }
        }
        return -1;
    }

    /*
     * Insertion sort — included to demonstrate an O(n²) algorithm.
     *
     * How it works: pretend the left part of the list is already sorted.
     * Pick the next card (key), then slide it left past any cards with a
     * higher value until it finds its correct spot.
     *
     * On a shuffled 52-card deck this will take up to 52² = 2,704 comparisons
     * in the worst case, but in practice it's much faster because runs of
     * already-sorted cards let the inner loop exit early.
     */
    public void insertionSort() {
        int n = cards.size();
        for (int i = 1; i < n; i++) {
            Card key = cards.get(i);
            int j = i - 1;
            // shift cards with higher value one position to the right
            while (j >= 0 && cards.get(j).getValue() > key.getValue()) {
                cards.set(j + 1, cards.get(j));
                j--;
            }
            cards.set(j + 1, key);
        }
        System.out.println("Deck sorted by rank (insertion sort).");
    }

    // Prints the remaining cards in rows of 13 — one row per suit, roughly.
    public void display() {
        if (cards.isEmpty()) {
            System.out.println("  (deck is empty)");
            return;
        }
        System.out.println("  Deck — " + cards.size() + " card(s) remaining:");
        int col = 0;
        for (Card c : cards) {
            System.out.print("  " + c);
            if (++col % 13 == 0) System.out.println();
        }
        if (col % 13 != 0) System.out.println();
    }

    public int        size()     { return cards.size(); }
    public boolean    isEmpty()  { return cards.isEmpty(); }
    public List<Card> getCards() { return Collections.unmodifiableList(cards); }
}


// =============================================================================
// PLAYER
// Represents one player sitting at the table.
// Their hand is just an ArrayList — cards get added one at a time as they're
// dealt, and we occasionally need to search or total them up.
// =============================================================================

class Player {

    private final String name;
    private final ArrayList<Card> hand;

    Player(String name) {
        this.name = name;
        this.hand = new ArrayList<>();
    }

    // Called by the dealer each time a card is dealt to this player. O(1) append.
    public void receiveCard(Card card) {
        hand.add(card);
    }

    // Plays (removes) a card at a specific position.
    // Worth noting: ArrayList removal in the middle is O(n) because every card
    // after the gap has to shift left by one slot.
    public Card playCard(int index) {
        if (index < 0 || index >= hand.size()) {
            throw new IndexOutOfBoundsException(
                    name + " doesn't have a card at index " + index
            );
        }
        return hand.remove(index);
    }

    public void clearHand() {
        hand.clear();
    }

    // Adds up all the card values by walking through the hand once. O(n).
    public int handValue() {
        int total = 0;
        for (Card c : hand) {
            total += c.getValue();
        }
        return total;
    }

    /*
     * Same thing as handValue(), but done recursively — included here to show
     * how recursion works on a list.
     *
     * Base case:  we've gone past the last card, so return 0.
     * Recursive:  value of current card + value of all remaining cards.
     *
     * Call it with index=0 to start from the beginning.
     * The call stack grows to depth n (hand size), so don't use this on
     * a hand of 10,000 cards — but for a normal card game, totally fine.
     */
    public int handValueRecursive(int index) {
        if (index == hand.size()) return 0; // base case — nothing left to add
        return hand.get(index).getValue() + handValueRecursive(index + 1);
    }

    /*
     * Searches the player's hand for a specific card.
     * Straightforward linear scan — O(n), where n is the number of cards held.
     * Returns the position in hand, or -1 if the player doesn't have that card.
     */
    public int findCard(Card.Suit suit, Card.Rank rank) {
        for (int i = 0; i < hand.size(); i++) {
            Card c = hand.get(i);
            if (c.getSuit() == suit && c.getRank() == rank) {
                return i;
            }
        }
        return -1;
    }

    public void displayHand() {
        System.out.print("  " + String.format("%-12s", name + ":"));
        if (hand.isEmpty()) {
            System.out.println("(no cards yet)");
        } else {
            for (Card c : hand) System.out.print(" " + c);
            System.out.printf("   |  total: %d%n", handValue());
        }
    }

    public String     getName()  { return name; }
    public int        handSize() { return hand.size(); }
    public boolean    hasCards() { return !hand.isEmpty(); }
    public List<Card> getHand()  { return Collections.unmodifiableList(hand); }
}


// =============================================================================
// DEALER
// The Dealer knows about the deck and all the players.
// Its main job is to hand out cards fairly and figure out who won.
//
// Players are stored in an ArrayList so we can easily loop through them
// in order during the round-robin deal.
// =============================================================================

class Dealer {

    private final Deck deck;
    private final ArrayList<Player> players;

    Dealer(Deck deck) {
        this.deck    = deck;
        this.players = new ArrayList<>();
    }

    public void addPlayer(Player player) {
        players.add(player);
        System.out.println("  Added player: " + player.getName());
    }

    public void clearPlayers() {
        players.clear();
    }

    /*
     * Deals cards round-robin — one card to each player per round, repeated
     * until everyone has the requested number of cards.
     *
     * Why round-robin instead of giving all cards to player 1 first, then player 2?
     * Because that's how real card games work, and it means the order cards
     * come off the deck is the same as at a real table.
     *
     * Time complexity: O(p * c) where p = number of players, c = cards each.
     * In practice that's at most 52 operations for a standard game.
     */
    public void dealCards(int cardsPerPlayer) {
        if (players.isEmpty()) {
            System.out.println("No players to deal to.");
            return;
        }

        int totalNeeded = cardsPerPlayer * players.size();
        if (deck.size() < totalNeeded) {
            System.out.printf("Not enough cards. Need %d, have %d.%n",
                    totalNeeded, deck.size());
            return;
        }

        // Clear out any cards from a previous round
        for (Player p : players) p.clearHand();

        System.out.printf("%nDealing %d card(s) to each of %d player(s)...%n",
                cardsPerPlayer, players.size());

        for (int round = 0; round < cardsPerPlayer; round++) {
            for (Player p : players) {
                Card card = deck.dealCard();
                if (card != null) p.receiveCard(card);
            }
        }

        System.out.println("Done. " + deck.size() + " card(s) left in the deck.");
    }

    public void displayAllHands() {
        System.out.println("\n--- Hands ---");
        for (Player p : players) {
            p.displayHand();
        }
        System.out.println("-------------");
    }

    /*
     * Single pass through all players to find the highest hand value.
     * O(p * h) — p players, each with a hand of size h.
     *
     * This is just a standard "find the max" loop — nothing tricky here.
     */
    public Player determineWinner() {
        if (players.isEmpty()) return null;

        Player winner = players.get(0);
        for (int i = 1; i < players.size(); i++) {
            if (players.get(i).handValue() > winner.handValue()) {
                winner = players.get(i);
            }
        }
        return winner;
    }

    /*
     * Shows the final scoreboard, sorted by hand value (highest first).
     *
     * We use a simple bubble sort here since the number of players is tiny —
     * even with 8 players that's only 28 comparisons. Using Collections.sort()
     * would be fine too, but the bubble sort makes the O(p²) complexity visible.
     */
    public void announceWinner() {
        if (players.isEmpty()) {
            System.out.println("No players in the game.");
            return;
        }

        // Copy the list so we don't mess up the original player order
        List<Player> ranked = new ArrayList<>(players);

        // Bubble sort descending by hand value
        for (int i = 0; i < ranked.size() - 1; i++) {
            for (int j = 0; j < ranked.size() - i - 1; j++) {
                if (ranked.get(j).handValue() < ranked.get(j + 1).handValue()) {
                    Player temp = ranked.get(j);
                    ranked.set(j, ranked.get(j + 1));
                    ranked.set(j + 1, temp);
                }
            }
        }

        System.out.println("\n--- Scoreboard ---");
        for (int i = 0; i < ranked.size(); i++) {
            Player p = ranked.get(i);
            System.out.printf("  %d. %-12s  %d pts%n", i + 1, p.getName(), p.handValue());
        }
        System.out.println("------------------");

        Player winner = ranked.get(0);
        System.out.println("Winner: " + winner.getName()
                + " with " + winner.handValue() + " points!");
        System.out.println("------------------");
    }

    public List<Player> getPlayers()  { return players; }
    public int          playerCount() { return players.size(); }
    public Deck         getDeck()     { return deck; }
}


// =============================================================================
// COMPLEXITY ANALYZER
// This class exists purely to talk about Big-O in a concrete way.
//
// Instead of just listing complexities in a table, it actually times each
// operation so you can see the theory connect to real numbers. The times
// will vary run to run (JVM warmup, OS scheduling, etc.), but the relative
// sizes should roughly match what the Big-O notation predicts.
// =============================================================================

class ComplexityAnalyzer {

    public static void printComplexityReport() {
        printTable();
        System.out.println();
        runBenchmarks();
    }

    private static void printTable() {
        System.out.println("\n+---------------------------+---------------+--------------------+");
        System.out.println("|  Operation                |  Complexity   |  Notes             |");
        System.out.println("+---------------------------+---------------+--------------------+");
        row("Build deck",                "O(n)",     "n = 52 always");
        row("Fisher-Yates shuffle",      "O(n)",     "in-place, uniform");
        row("Deal one card",             "O(1)",     "remove last element");
        row("Deal to all players",       "O(p * c)", "p players, c cards");
        row("Linear search",             "O(n)",     "up to 52 checks");
        row("Insertion sort",            "O(n^2)",   "best O(n) if sorted");
        row("Hand value (iterative)",    "O(h)",     "h = cards in hand");
        row("Hand value (recursive)",    "O(h)",     "stack depth = h");
        row("Find winner",               "O(p * h)", "one pass over players");
        row("Scoreboard sort",           "O(p^2)",   "bubble sort, p tiny");
        row("ArrayList get(i)",          "O(1)",     "direct index access");
        row("ArrayList add at end",      "O(1)*",    "amortised");
        row("ArrayList remove (middle)", "O(n)",     "shifts elements left");
        System.out.println("+---------------------------+---------------+--------------------+");
        System.out.println("  * The occasional resize is O(n), but happens rarely enough");
        System.out.println("    that the average cost stays constant.");
    }

    private static void row(String op, String complexity, String notes) {
        System.out.printf("|  %-25s|  %-13s|  %-18s|%n", op, complexity, notes);
    }

    /*
     * Times each key operation and prints how long it took in nanoseconds.
     *
     * A few caveats worth knowing:
     *   - First run is always slower due to JVM class loading and JIT warmup.
     *   - Nanosecond resolution doesn't mean nanosecond accuracy.
     *   - For 52 cards, everything is fast. The interesting complexity differences
     *     only become visible at larger scales.
     *
     * Even so, you should see deal (O(1)) finish faster than shuffle (O(n)),
     * and shuffle faster than insertion sort (O(n^2)).
     */
    private static void runBenchmarks() {
        System.out.println("--- Live timings (nanoseconds) ---");
        System.out.printf("  %-38s %s%n", "Operation", "Time");
        System.out.println("  " + "-".repeat(50));

        // build
        long t = System.nanoTime();
        Deck d = new Deck();
        System.out.printf("  %-38s %,d ns%n", "Build 52-card deck", System.nanoTime() - t);

        // shuffle
        t = System.nanoTime();
        d.shuffle();
        System.out.printf("  %-38s %,d ns%n", "Fisher-Yates shuffle", System.nanoTime() - t);

        // deal one card
        t = System.nanoTime();
        d.dealCard();
        System.out.printf("  %-38s %,d ns%n", "Deal one card", System.nanoTime() - t);

        // linear search (rebuild so we have something to search)
        d.reset();
        t = System.nanoTime();
        d.linearSearch(Card.Suit.SPADES, Card.Rank.ACE); // worst case — it's near the end
        System.out.printf("  %-38s %,d ns%n", "Linear search", System.nanoTime() - t);

        // insertion sort (shuffle first so it's not already sorted)
        d.reset();
        d.shuffle();
        t = System.nanoTime();
        d.insertionSort();
        System.out.printf("  %-38s %,d ns%n", "Insertion sort", System.nanoTime() - t);

        // recursive hand value
        Player p = new Player("BenchPlayer");
        d.reset();
        for (int i = 0; i < 13; i++) p.receiveCard(d.dealCard());
        t = System.nanoTime();
        p.handValueRecursive(0);
        System.out.printf("  %-38s %,d ns%n", "Recursive hand value (13 cards)", System.nanoTime() - t);

        System.out.println("  " + "-".repeat(50));
        System.out.println("  (times vary — run a few times to get a feel for the range)");
        System.out.println();
    }
}


// =============================================================================
// MAIN — entry point and menu loop
//
// The default game starts with 4 players (Alice, Bob, Charlie, Diana).
// Shuffle the deck first, then deal, then see who wins.
// =============================================================================

public class Main {

    // ANSI colour codes — makes the terminal output much easier to read.
    // If your terminal doesn't support ANSI codes these will just show as
    // little garbage characters; replace with "" if needed.
    private static final String RESET  = "\u001B[0m";
    private static final String CYAN   = "\u001B[36m";
    private static final String YELLOW = "\u001B[33m";
    private static final String GREEN  = "\u001B[32m";
    private static final String BOLD   = "\u001B[1m";

    private static final Deck    deck    = new Deck();
    private static final Dealer  dealer  = new Dealer(deck);
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        printBanner();
        setupDefaultGame();

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Your choice: ");
            System.out.println();

            switch (choice) {
                case 1  -> deck.reset();
                case 2  -> deck.shuffle();
                case 3  -> dealCards();
                case 4  -> dealer.displayAllHands();
                case 5  -> dealer.announceWinner();
                case 6  -> deck.display();
                case 7  -> searchDeck();
                case 8  -> sortDeck();
                case 9  -> addPlayer();
                case 10 -> showRecursionDemo();
                case 11 -> ComplexityAnalyzer.printComplexityReport();
                case 12 -> runFullDemo();
                case 0  -> {
                    System.out.println(GREEN + "Thanks for playing. Goodbye!" + RESET);
                    running = false;
                }
                default -> System.out.println("Not a valid option — try again.");
            }
        }

        scanner.close();
    }

    // Adds 4 default players so the game is ready to go immediately.
    private static void setupDefaultGame() {
        System.out.println(CYAN + "Setting up a 4-player game..." + RESET);
        dealer.addPlayer(new Player("Alice"));
        dealer.addPlayer(new Player("Bob"));
        dealer.addPlayer(new Player("Charlie"));
        dealer.addPlayer(new Player("Diana"));
        System.out.println();
    }

    private static void dealCards() {
        int n = readInt("How many cards per player? (1-13): ");
        if (n < 1 || n > 13) {
            System.out.println("Please pick a number between 1 and 13.");
            return;
        }
        dealer.dealCards(n);
    }

    private static void searchDeck() {
        System.out.println("Suits: HEARTS  DIAMONDS  CLUBS  SPADES");
        System.out.print("Enter suit: ");
        String suitInput = scanner.next().toUpperCase();

        System.out.println("Ranks: TWO THREE FOUR FIVE SIX SEVEN EIGHT NINE TEN JACK QUEEN KING ACE");
        System.out.print("Enter rank: ");
        String rankInput = scanner.next().toUpperCase();

        try {
            Card.Suit suit = Card.Suit.valueOf(suitInput);
            Card.Rank rank = Card.Rank.valueOf(rankInput);
            int index = deck.linearSearch(suit, rank);

            if (index == -1) {
                System.out.println("That card isn't in the deck right now — it was probably already dealt.");
            } else {
                System.out.println("Found " + new Card(suit, rank) + " at position " + index + " in the deck.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Didn't recognise that suit or rank — check the spelling and try again.");
        }
    }

    private static void sortDeck() {
        System.out.println("Resetting and sorting the deck by rank (insertion sort)...");
        deck.reset();
        deck.insertionSort();
        deck.display();
    }

    private static void addPlayer() {
        System.out.print("Player name: ");
        String name = scanner.next();
        dealer.addPlayer(new Player(name));
        System.out.println("Now " + dealer.playerCount() + " player(s) in the game.");
    }

    /*
     * Shows that the iterative and recursive hand-value methods always agree.
     * Useful for convincing yourself (or a marker) that the recursive version
     * is actually correct.
     */
    private static void showRecursionDemo() {
        System.out.println("Comparing iterative vs recursive hand totals:");
        System.out.println();

        boolean anyCards = false;
        for (Player p : dealer.getPlayers()) {
            if (p.hasCards()) {
                anyCards = true;
                int iter  = p.handValue();
                int recur = p.handValueRecursive(0);
                String match = (iter == recur) ? "✓ match" : "✗ MISMATCH";
                System.out.printf("  %-12s iterative=%d   recursive=%d   %s%n",
                        p.getName(), iter, recur, match);
            }
        }

        if (!anyCards) {
            System.out.println("  No cards dealt yet — use option 3 first.");
        }
    }

    // Walks through every feature in sequence so you can see everything working together.
    private static void runFullDemo() {
        System.out.println(BOLD + "\n=== Full Demo ===" + RESET);

        System.out.println("\n1. Resetting the deck...");
        deck.reset();

        System.out.println("\n2. Shuffling...");
        deck.shuffle();

        System.out.println("\n3. Dealing 5 cards to each player...");
        dealer.dealCards(5);

        System.out.println("\n4. Everyone's hands:");
        dealer.displayAllHands();

        System.out.println("\n5. Checking recursive vs iterative totals:");
        showRecursionDemo();

        System.out.println("\n6. Searching for King of Hearts in remaining deck...");
        int idx = deck.linearSearch(Card.Suit.HEARTS, Card.Rank.KING);
        if (idx >= 0) {
            System.out.println("   Found it at position " + idx);
        } else {
            System.out.println("   It was dealt to one of the players.");
        }

        System.out.println("\n7. Who wins?");
        dealer.announceWinner();

        System.out.println("\n8. Sorting the remaining deck...");
        deck.insertionSort();
        deck.display();

        System.out.println("\n9. Complexity report:");
        ComplexityAnalyzer.printComplexityReport();

        System.out.println(BOLD + "=== Demo complete ===" + RESET);
    }

    private static void printBanner() {
        System.out.println(CYAN + BOLD);
        System.out.println("  +-----------------------------------------------+");
        System.out.println("  |        Card Shuffler and Dealer  v1.0          |");
        System.out.println("  |    DSA Project — Java Collections Framework    |");
        System.out.println("  +-----------------------------------------------+");
        System.out.println(RESET);
    }

    private static void printMenu() {
        System.out.println(YELLOW + "\n--- Menu ---" + RESET);
        System.out.println("  1.  Reset deck");
        System.out.println("  2.  Shuffle deck");
        System.out.println("  3.  Deal cards");
        System.out.println("  4.  Show all hands");
        System.out.println("  5.  Announce winner");
        System.out.println("  6.  Show deck");
        System.out.println("  7.  Search deck");
        System.out.println("  8.  Sort deck (insertion sort)");
        System.out.println("  9.  Add player");
        System.out.println("  10. Recursion demo");
        System.out.println("  11. Big-O complexity report");
        System.out.println("  12. Run full demo");
        System.out.println("  0.  Exit");
        System.out.println(YELLOW + "------------" + RESET);
    }

    // Keeps prompting until the user gives us an actual integer.
    private static int readInt(String prompt) {
        System.out.print(prompt);
        while (!scanner.hasNextInt()) {
            scanner.next();
            System.out.print(prompt);
        }
        return scanner.nextInt();
    }
}
