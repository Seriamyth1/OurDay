import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;
import org.junit.platform.engine.TestExecutionResult;

import java.io.PrintWriter;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;
import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;

/**
 * Runs every JUnit test in src/test/java without Maven.
 * Used by run-tests.sh; prints one line per test and a summary,
 * and exits with code 1 if anything failed (so scripts can detect it).
 */
public class RunAllTests {
    public static void main(String[] args) {
        LauncherDiscoveryRequest request = request().selectors(selectPackage("")).build();
        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener summary = new SummaryGeneratingListener();
        TestExecutionListener printer = new TestExecutionListener() {
            @Override
            public void executionFinished(TestIdentifier id, TestExecutionResult result) {
                if (!id.isTest()) {
                    return;
                }
                String mark = result.getStatus() == TestExecutionResult.Status.SUCCESSFUL ? "  ok    " : "  FAIL  ";
                String where = id.getParentIdObject().map(Object::toString).orElse("")
                    .replaceAll(".*class:([^\\]]+)].*", "$1");
                System.out.println(mark + where + " > " + id.getDisplayName());
                result.getThrowable().ifPresent(t -> System.out.println("        " + t));
            }
        };
        launcher.execute(request, summary, printer);

        TestExecutionSummary s = summary.getSummary();
        System.out.println();
        System.out.printf("Tests run: %d, passed: %d, failed: %d%n",
            s.getTestsFoundCount(), s.getTestsSucceededCount(), s.getTotalFailureCount());
        if (s.getTotalFailureCount() > 0) {
            s.printFailuresTo(new PrintWriter(System.out), 15);
            System.out.println("TESTS FAILED");
            System.exit(1);
        }
        System.out.println("ALL TESTS PASSED");
    }
}
