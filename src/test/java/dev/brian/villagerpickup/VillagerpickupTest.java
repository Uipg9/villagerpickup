package dev.brian.villagerpickup;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VillagerpickupTest {
	@Test
	void idUsesModNamespace() {
		var id = Villagerpickup.id("example");
		assertEquals(Villagerpickup.MOD_ID, id.getNamespace());
		assertEquals("example", id.getPath());
	}

	@Test
	void langKeyFollowsMinecraftConvention() {
		assertEquals("item.villagerpickup.example", Villagerpickup.langKey("item", "example"));
	}
}
