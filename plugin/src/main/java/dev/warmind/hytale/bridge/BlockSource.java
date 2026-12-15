package dev.warmind.hytale.bridge;

/** Anything that can answer "what block is here", so route code can be tested without a running game. */
public interface BlockSource {
    Block at(int x, int y, int z);
}
