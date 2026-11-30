package net.minebo.cobalt.service.scoreboard.animation;

import lombok.Getter;
import net.minebo.cobalt.util.Coloring;

import java.util.ArrayList;
import java.util.List;

/**
 * Text that cycles through frames, meant for scoreboard titles. There's no task behind it, the frame is
 * worked out from the clock whenever {@link #getCurrentFrame()} is called, so it can be kept in a static
 * field and never needs stopping.
 * <pre>
 * private static final TextAnimation TITLE = new TextAnimation("Raid", "&lt;#4ade80&gt;", "&lt;white&gt;");
 *
 * public String getTitle(Player player) {
 *     return TITLE.getCurrentFrame();
 * }
 * </pre>
 */
@Getter
public class TextAnimation {

    private final String text;
    private final String color1; // MiniMessage color, e.g. "<red>" or "<#ff0000>"
    private final String color2;
    private final AnimationType animationType;
    private final boolean bold;

    private final List<Frame> frames;
    private final long duration;
    private long startedAt = System.currentTimeMillis();

    public TextAnimation(String text, String color1, String color2) {
        this(text, color1, color2, AnimationType.DEFAULT, true);
    }

    public TextAnimation(String text, String color1, String color2, AnimationType animationType) {
        this(text, color1, color2, animationType, true);
    }

    public TextAnimation(String text, String color1, String color2, AnimationType animationType, boolean bold) {
        this.text = text;
        this.color1 = color1;
        this.color2 = color2;
        this.animationType = animationType;
        this.bold = bold;
        this.frames = generateFrames();
        this.duration = frames.stream().mapToLong(Frame::delay).sum();
    }

    /** Built from your own frames instead of a generated animation. */
    public TextAnimation(List<Frame> frames) {
        this.text = frames.isEmpty() ? "" : Coloring.strip(frames.get(0).text());
        this.color1 = "";
        this.color2 = "";
        this.animationType = null;
        this.bold = false;
        this.frames = List.copyOf(frames);
        this.duration = this.frames.stream().mapToLong(Frame::delay).sum();
    }

    public String getCurrentFrame() {
        if (frames.isEmpty()) return color1 + text;
        return frames.get(getCurrentStage()).text();
    }

    public int getCurrentStage() {
        if (frames.isEmpty() || duration <= 0) return 0;

        long elapsed = (System.currentTimeMillis() - startedAt) % duration;
        for (int stage = 0; stage < frames.size(); stage++) {
            elapsed -= frames.get(stage).delay();
            if (elapsed < 0) return stage;
        }
        return frames.size() - 1;
    }

    public int getFrameCount() {
        return frames.size();
    }

    /** Starts over from the first frame. */
    public void reset() {
        startedAt = System.currentTimeMillis();
    }

    private List<Frame> generateFrames() {
        if (animationType == AnimationType.DEFAULT) return generateDefaultAnimation();
        return new ArrayList<>();
    }

    private List<Frame> generateDefaultAnimation() {
        List<Frame> frames = new ArrayList<>();
        String boldTag = bold ? "<bold>" : "";
        String plainText = Coloring.strip(text);
        if (plainText.isEmpty()) plainText = text;

        // color2 sweeps left to right
        for (int i = 0; i < plainText.length(); i++) {
            String frame = color2 + boldTag + plainText.substring(0, i + 1)
                    + "<reset>" + color1 + boldTag + plainText.substring(i + 1);
            frames.add(new Frame(frame, 240));
        }

        // hold on color1
        frames.add(new Frame(color1 + boldTag + plainText, 240));

        // flash between the colors
        for (int i = 0; i < 3; i++) {
            frames.add(new Frame(color1 + boldTag + plainText, 350));
            frames.add(new Frame(color2 + boldTag + plainText, 350));
        }

        // rest before going again
        frames.add(new Frame(color1 + boldTag + plainText, 3000));
        return frames;
    }
}
