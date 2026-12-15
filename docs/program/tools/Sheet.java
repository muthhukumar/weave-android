import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.stream.*;
import javax.imageio.ImageIO;

/**
 * Puts many recorded pictures into a few labelled sheets, so they can be looked at together.
 *
 *   java docs/program/tools/Sheet.java WeaveButton          every folder WeaveButton and WeaveButton_*, all themes and text sizes
 *   java docs/program/tools/Sheet.java --changed            pictures that differ from the last commit: old beside new
 *
 * Writes build/sheets/*.png and prints the paths. Read those files. Run it from the root of the worktree.
 */
public class Sheet {
    static final int GAP = 12, LABEL = 18, WIDTH = 1560, HEIGHT = 1500;

    public static void main(String[] a) throws Exception {
        if (a.length == 0) { System.err.println("usage: java docs/program/tools/Sheet.java <WeaveName>... | --changed"); System.exit(2); }
        Path out = Paths.get("build/sheets");
        Files.createDirectories(out);
        // Only this run's old sheets: those of another component stay.
        Set<String> mine = new HashSet<>(List.of(a)); mine.add("changed");
        try (var old = Files.list(out)) {
            for (Path p : old.toList()) if (mine.contains(p.getFileName().toString().replaceAll("-\\d+\\.png$", ""))) Files.delete(p);
        }
        if (a[0].equals("--changed")) { changed(out); return; }
        for (String name : a) {
            List<Path> pictures = new ArrayList<>();
            for (String module : List.of("foundation", "components", "components-extended", "components-data", "templates", "catalog")) {
                Path dir = Paths.get(module, "src/test/snapshots");
                if (Files.isDirectory(dir)) try (var s = Files.walk(dir)) {
                    s.filter(p -> p.toString().endsWith(".png"))
                        .filter(p -> { String f = p.getParent().getFileName().toString(); return f.equals(name) || f.startsWith(name + "_"); }).forEach(pictures::add);
                }
            }
            if (pictures.isEmpty()) { System.err.println("no pictures for " + name + ". Fix: give the snapshot folder's name, and record first (t.py --record)"); System.exit(1); }
            Collections.sort(pictures);
            List<BufferedImage> cells = new ArrayList<>();
            for (Path p : pictures) cells.add(cell(p.getParent().getFileName() + " " + p.getFileName().toString().replace(".png", ""), ImageIO.read(p.toFile())));
            sheets(out, name, cells);
        }
    }

    static void changed(Path out) throws Exception {
        List<BufferedImage> cells = new ArrayList<>();
        for (String f : new String(git("diff", "--name-only", "--diff-filter=M", "HEAD", "--", "*.png")).lines().toList()) {
            BufferedImage old = ImageIO.read(new java.io.ByteArrayInputStream(git("show", "HEAD:" + f))), now = ImageIO.read(new File(f));
            Path p = Paths.get(f);
            String where = p.getParent().getFileName() + " " + p.getFileName();
            BufferedImage both = new BufferedImage(old.getWidth() + now.getWidth() + GAP, Math.max(old.getHeight(), now.getHeight()), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = both.createGraphics();
            g.setColor(Color.MAGENTA); g.fillRect(0, 0, both.getWidth(), both.getHeight());
            g.drawImage(old, 0, 0, null); g.drawImage(now, old.getWidth() + GAP, 0, null); g.dispose();
            cells.add(cell(where + ": old | new, " + different(old, now) + " pixels differ", both));
        }
        if (cells.isEmpty()) System.out.println("no recorded picture differs from the last commit"); else sheets(out, "changed", cells);
    }

    static String different(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return "size changed;";
        int n = 0;
        for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) if (a.getRGB(x, y) != b.getRGB(x, y)) n++;
        return String.valueOf(n);
    }

    static byte[] git(String... args) throws Exception {
        List<String> c = new ArrayList<>(List.of("git")); c.addAll(List.of(args));
        Process p = new ProcessBuilder(c).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        byte[] b = p.getInputStream().readAllBytes();
        if (p.waitFor() != 0) throw new IllegalStateException("git " + String.join(" ", args) + " failed");
        return b;
    }

    static BufferedImage cell(String label, BufferedImage picture) {
        Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        BufferedImage c = new BufferedImage(Math.max(picture.getWidth(), 200), picture.getHeight() + LABEL, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = c.createGraphics();
        g.setColor(Color.MAGENTA); g.fillRect(0, 0, c.getWidth(), c.getHeight());
        g.setColor(Color.BLACK); g.fillRect(0, 0, c.getWidth(), LABEL);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(font); g.setColor(Color.WHITE); g.drawString(label, 4, 13);
        g.drawImage(picture, 0, LABEL, null); g.dispose();
        return c;
    }

    static void sheets(Path out, String name, List<BufferedImage> cells) throws Exception {
        int page = 1, i = 0;
        while (i < cells.size()) {
            BufferedImage sheet = new BufferedImage(Math.max(WIDTH, cells.get(i).getWidth()), Math.max(HEIGHT, cells.get(i).getHeight()), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = sheet.createGraphics();
            g.setColor(Color.MAGENTA); g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            int x = 0, y = 0, row = 0, first = i;
            for (; i < cells.size(); i++) {
                BufferedImage c = cells.get(i);
                if (x > 0 && x + c.getWidth() > sheet.getWidth()) { x = 0; y += row + GAP; row = 0; }
                if (i > first && y + c.getHeight() > sheet.getHeight()) break;
                g.drawImage(c, x, y, null);
                x += c.getWidth() + GAP; row = Math.max(row, c.getHeight());
            }
            g.dispose();
            File f = out.resolve(name + "-" + page++ + ".png").toFile();
            ImageIO.write(sheet.getSubimage(0, 0, sheet.getWidth(), Math.min(sheet.getHeight(), y + row)), "png", f);
            System.out.println(f + "  (" + (i - first) + " pictures)");
        }
    }
}
