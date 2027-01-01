package dev.cubism.client.compat.sable;

/** A ship on the client, whose poses are kept in the region of the local player. */
public interface ShownShip {
	/** Moves the poses into a region. The ship keeps its place on the cube. */
	void cubism$show(int region);
}
