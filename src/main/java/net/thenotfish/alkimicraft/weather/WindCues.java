package net.thenotfish.alkimicraft.weather;

/** Client presentation curves use the local fraction of a full gale. */
public final class WindCues {
    private WindCues() {}

    public static float chance(float wind) {
        return wind < .05f ? 0 : .055f + .58f * wind * wind;
    }

    public static float drift(float wind) { return .32f * wind; }
    public static float volume(float wind) { return wind * (.08f + .38f * wind); }
    public static float pitch(float wind) { return .54f + .42f * wind; }
}
