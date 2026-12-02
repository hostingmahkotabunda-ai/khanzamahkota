package bridging;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class SatuSehatMedicationStatementReviewTest {
    @Test public void uniqueExactMappingCanBeSuggested() {
        SatuSehatRekonsiliasiReviewDialog.Candidate c=new SatuSehatRekonsiliasiReviewDialog.Candidate(
                "Obat Contoh 500 mg", "92000001", "Obat Contoh 500 mg Tablet");
        assertSame(c,SatuSehatRekonsiliasiReviewDialog.uniqueExact(Arrays.asList(c),"OBAT CONTOH 500MG"));
    }

    @Test public void similarNameIsNotSelectedAutomatically() {
        SatuSehatRekonsiliasiReviewDialog.Candidate c=new SatuSehatRekonsiliasiReviewDialog.Candidate(
                "Obat Contoh 500 mg Tablet", "92000001", "Obat Contoh 500 mg Tablet");
        assertNull(SatuSehatRekonsiliasiReviewDialog.uniqueExact(Arrays.asList(c),"Obat Contoh"));
    }

    @Test public void ambiguousExactNameRequiresSelection() {
        SatuSehatRekonsiliasiReviewDialog.Candidate a=new SatuSehatRekonsiliasiReviewDialog.Candidate(
                "Obat Contoh", "92000001", "Obat Contoh 500 mg Tablet");
        SatuSehatRekonsiliasiReviewDialog.Candidate b=new SatuSehatRekonsiliasiReviewDialog.Candidate(
                "Obat Contoh", "92000002", "Obat Contoh 250 mg Tablet");
        assertNull(SatuSehatRekonsiliasiReviewDialog.uniqueExact(Arrays.asList(a,b),"Obat Contoh"));
    }

    @Test public void readyRequiresReviewedFieldsAndEncounter() {
        SatuSehatMedicationStatementService.Row row=new SatuSehatMedicationStatementService.Row();
        row.nik="1234567890123456";row.encounter="encounter-test";
        assertEquals("Perlu tinjauan obat",SatuSehatKirimMedicationStatement.readiness(row));
        row.status="active";row.mode="KFA (obat luar faskes)";row.medicine="92000001";
        row.display="Obat contoh";row.informationSource="Pasien sendiri";
        assertEquals("Siap kirim",SatuSehatKirimMedicationStatement.readiness(row));
        row.encounter="";
        assertEquals("Perlu ID Encounter",SatuSehatKirimMedicationStatement.readiness(row));
        row.encounter="encounter-test";row.remoteId="remote-test";
        assertEquals("Sudah terkirim",SatuSehatKirimMedicationStatement.readiness(row));
    }
}
