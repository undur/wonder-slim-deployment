package sjip.wotaskd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class DeployerTest {

	/**
	 * A moved-aside build that won't delete (a root-owned relic, say) is reported and skipped.
	 * It must not throw, since that would fail a deploy whose new build is already installed, before its instances are bounced.
	 */
	@Test
	public void undeletableBuildIsReportedNotThrown( @TempDir final Path directory ) throws IOException {
		assumeFalse( "root".equals( System.getProperty( "user.name" ) ), "root can delete regardless of permissions" );

		final Path stuck = build( directory, "xApp_2026_09_08_09_04_20.woa" );
		final Path old = build( directory, "xApp_2026_10_01_12_00_00.woa" );
		final Path kept = build( directory, "xApp_2026_11_01_12_00_00.woa" );

		// Deleting the bundle's files needs write permission on the bundle directory itself
		Files.setPosixFilePermissions( stuck, PosixFilePermissions.fromString( "r-xr-xr-x" ) );

		try {
			final List<String> report = Deployer.pruneRetainedBuilds( directory, "App", 1 );

			assertTrue( Files.exists( stuck ) );
			assertFalse( Files.exists( old ) );
			assertTrue( Files.exists( kept ) );
			assertEquals( 2, report.size(), report.toString() );
			assertTrue( report.get( 0 ).startsWith( "could not prune xApp_2026_09_08_09_04_20.woa: java.nio.file.AccessDeniedException" ), report.get( 0 ) );
			assertTrue( report.get( 1 ).startsWith( "pruned 1 older build," ), report.get( 1 ) );
		}
		finally {
			Files.setPosixFilePermissions( stuck, PosixFilePermissions.fromString( "rwxr-xr-x" ) ); // So @TempDir can clean up
		}
	}

	private static Path build( final Path directory, final String name ) throws IOException {
		final Path bundle = Files.createDirectories( directory.resolve( name ) );
		Files.writeString( bundle.resolve( "config.txt" ), "config" );
		return bundle;
	}
}
