package bridging;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/** Clinical review captured while recording each reconciled medicine. */
public final class SatuSehatRekonsiliasiReviewDialog extends JDialog {
    public static final class Review {
        public final String status, mode, medicine, display, informationSource;
        Review(String status, String mode, String medicine, String display, String informationSource) {
            this.status=status;this.mode=mode;this.medicine=medicine;this.display=display;this.informationSource=informationSource;
        }
    }
    static final class Candidate {
        final String local,code,display;
        Candidate(String local,String code,String display){this.local=local;this.code=code;this.display=display;}
        @Override public String toString(){return local+"  →  "+code+"  ·  "+display;}
    }
    private static String normalized(String value){return value==null?"":value.toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]","");}
    static Candidate uniqueExact(List<Candidate> candidates,String name){
        Candidate match=null;String target=normalized(name);
        for(Candidate c:candidates)if(!target.isEmpty()&&(target.equals(normalized(c.local))||target.equals(normalized(c.display)))){
            if(match!=null&&(!match.code.equals(c.code)||!match.display.equals(c.display)))return null;
            match=c;
        }
        return match;
    }

    private final Connection db;
    private final String medicineName;
    private final JTextField search=new JTextField(22),code=new JTextField(18),display=new JTextField(32),otherSource=new JTextField(28);
    private final JComboBox<Candidate> candidates=new JComboBox<Candidate>();
    private final JComboBox<String> status=new JComboBox<String>(new String[]{"Pilih status penggunaan","active - masih digunakan","completed - selesai","stopped - dihentikan","on-hold - ditunda","not-taken - tidak diminum","unknown - belum diketahui"});
    private final JComboBox<String> origin=new JComboBox<String>(new String[]{"Pilih asal obat","KFA (obat luar faskes)","Medication (faskes ini)"});
    private final JComboBox<String> source=new JComboBox<String>(new String[]{"Pilih pemberi informasi","Pasien sendiri","Referensi SATUSEHAT lain"});
    private final JLabel hint=new JLabel("Cocokkan produk, kekuatan, dan bentuk obat sebelum menyimpan.");
    private final JButton find=new JButton("Cari mapping"),online=new JButton("Cari KFA online");
    private Review result;
    private boolean loadingCandidates;

    public SatuSehatRekonsiliasiReviewDialog(Window owner,Connection connection,String medicine){
        super(owner,"Tinjauan Obat untuk SATUSEHAT",ModalityType.APPLICATION_MODAL);
        db=connection;medicineName=medicine;search.setText(medicine);
        JPanel root=new JPanel(new BorderLayout(10,12));root.setBackground(new Color(245,249,251));
        root.setBorder(javax.swing.BorderFactory.createEmptyBorder(16,18,16,18));setContentPane(root);
        JLabel heading=new JLabel("Tinjau riwayat obat");heading.setFont(new Font("Segoe UI",Font.BOLD,20));heading.setForeground(new Color(26,53,69));
        JPanel top=new JPanel(new BorderLayout(0,5));top.setOpaque(false);top.add(heading,BorderLayout.NORTH);
        JLabel subtitle=new JLabel("Pilihan ini disimpan lokal bersama rekonsiliasi. Belum dikirim ke SATUSEHAT.");top.add(subtitle,BorderLayout.SOUTH);root.add(top,BorderLayout.NORTH);
        JPanel form=new JPanel(new GridBagLayout());form.setBackground(Color.WHITE);form.setBorder(javax.swing.BorderFactory.createEmptyBorder(12,14,12,14));
        GridBagConstraints g=new GridBagConstraints();g.insets=new Insets(5,5,5,5);g.fill=GridBagConstraints.HORIZONTAL;
        row(form,g,0,"Obat dalam rekonsiliasi",new JLabel(medicineName));
        row(form,g,1,"Status penggunaan",status);
        row(form,g,2,"Asal obat",origin);
        JPanel lookup=new JPanel(new FlowLayout(FlowLayout.LEFT,5,0));lookup.setOpaque(false);lookup.add(search);lookup.add(find);lookup.add(online);
        row(form,g,3,"Cari obat ter-mapping",lookup);
        candidates.setPreferredSize(new Dimension(450,28));row(form,g,4,"Kandidat mapping",candidates);
        row(form,g,5,"Kode KFA / Medication/ID",code);
        row(form,g,6,"Nama resmi KFA",display);
        row(form,g,7,"Pemberi informasi",source);
        row(form,g,8,"Referensi jika bukan pasien",otherSource);
        root.add(form,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new BorderLayout(0,8));bottom.setOpaque(false);hint.setForeground(new Color(127,83,29));bottom.add(hint,BorderLayout.NORTH);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.setOpaque(false);
        JButton skip=new JButton("Lanjut tanpa tinjauan"),save=new JButton("Simpan tinjauan");
        actions.add(skip);actions.add(save);bottom.add(actions,BorderLayout.SOUTH);root.add(bottom,BorderLayout.SOUTH);
        find.addActionListener(e->lookup());search.addActionListener(e->lookup());online.addActionListener(e->online());
        candidates.addActionListener(e->{if(!loadingCandidates){Candidate c=(Candidate)candidates.getSelectedItem();if(c!=null){code.setText(c.code);display.setText(c.display);}}});
        origin.addActionListener(e->updateOrigin());
        source.addActionListener(e->otherSource.setEnabled(source.getSelectedIndex()==2));
        skip.addActionListener(e->dispose());save.addActionListener(e->save());
        otherSource.setEnabled(false);display.setEditable(false);updateOrigin();
        setSize(790,555);setLocationRelativeTo(owner);setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        javax.swing.SwingUtilities.invokeLater(this::lookup);
    }

    private static void row(JPanel panel,GridBagConstraints g,int y,String label,java.awt.Component field){
        g.gridy=y;g.gridx=0;g.weightx=0;panel.add(new JLabel(label),g);
        g.gridx=1;g.weightx=1;panel.add(field,g);
    }
    private void updateOrigin(){
        boolean kfa=origin.getSelectedIndex()==1;
        display.setEnabled(kfa);candidates.setEnabled(kfa);find.setEnabled(kfa);online.setEnabled(kfa);
        code.setEditable(!kfa);code.setText("");display.setText("");
        if(kfa){Candidate selected=(Candidate)candidates.getSelectedItem();
            if(selected!=null){code.setText(selected.code);display.setText(selected.display);}}
    }
    private void lookup(){
        final String term=search.getText().trim();find.setEnabled(false);hint.setText("Mencari mapping obat yang sudah tersimpan...");
        new SwingWorker<List<Candidate>,Void>(){
            @Override protected List<Candidate> doInBackground()throws Exception{
                List<Candidate> found=new ArrayList<Candidate>();
                String keyword="";
                for(String part:term.split("[^A-Za-z0-9]+"))if(part.length()>keyword.length())keyword=part;
                if(keyword.length()<4)keyword=term;
                String sql="select b.nama_brng,m.obat_code,m.obat_display from satu_sehat_mapping_obat m "
                        +"join databarang b on b.kode_brng=m.kode_brng where m.obat_system='http://sys-ids.kemkes.go.id/kfa' "
                        +"and m.obat_code regexp '^9[23][0-9]{6}$' "
                        +"and m.obat_display is not null and m.obat_display<>'' "
                        +"and (b.nama_brng like ? or m.obat_display like ? or b.nama_brng like ? or m.obat_display like ?) "
                        +"order by case when b.nama_brng like ? or m.obat_display like ? then 0 else 1 end,b.nama_brng limit 60";
                try(PreparedStatement p=db.prepareStatement(sql)){
                    p.setString(1,"%"+term+"%");p.setString(2,"%"+term+"%");
                    p.setString(3,"%"+keyword+"%");p.setString(4,"%"+keyword+"%");
                    p.setString(5,"%"+term+"%");p.setString(6,"%"+term+"%");
                    try(ResultSet r=p.executeQuery()){while(r.next())found.add(new Candidate(r.getString(1),r.getString(2),r.getString(3)));}
                }
                return found;
            }
            @Override protected void done(){
                find.setEnabled(origin.getSelectedIndex()==1);
                loadingCandidates=true;candidates.removeAllItems();code.setText("");display.setText("");
                try{
                    List<Candidate> found=get();
                    for(Candidate c:found)candidates.addItem(c);
                    Candidate exact=uniqueExact(found,medicineName);
                    if(exact!=null){candidates.setSelectedItem(exact);code.setText(exact.code);display.setText(exact.display);hint.setText("Mapping tepat ditemukan. Petugas tetap perlu memeriksa kekuatan dan bentuk obat.");}
                    else {candidates.setSelectedIndex(-1);hint.setText(found.isEmpty()?"Belum ada kandidat. Ubah kata pencarian atau cari KFA online.":"Pilih kandidat yang sesuai; nama mirip tidak dipilih otomatis.");}
                }catch(Exception e){hint.setText("Mapping lokal belum dapat dibaca. Cari kode melalui referensi KFA online.");}
                finally{loadingCandidates=false;}
            }
        }.execute();
    }
    private void online(){
        SatuSehatReferensiObatKFA dialog=new SatuSehatReferensiObatKFA(null,true);
        dialog.setLocationRelativeTo(this);dialog.setVisible(true);
        JTable table=dialog.getTable();int selected=table.getSelectedRow();
        if(selected>=0){String selectedCode=String.valueOf(table.getValueAt(selected,0));
            if(selectedCode.matches("9[23][0-9]{6}")){code.setText(selectedCode);display.setText(String.valueOf(table.getValueAt(selected,1)));hint.setText("KFA dipilih. Periksa kesesuaian obat sebelum menyimpan.");}
        }
        dialog.dispose();
    }
    private void save(){
        try{
            String selectedStatus=String.valueOf(status.getSelectedItem());
            selectedStatus=selectedStatus.contains(" - ")?selectedStatus.substring(0,selectedStatus.indexOf(" - ")):"";
            String selectedMode=origin.getSelectedIndex()==0?"":String.valueOf(origin.getSelectedItem());
            String selectedSource=source.getSelectedIndex()==1?SatuSehatMedicationStatementPayload.PATIENT_SOURCE:
                    source.getSelectedIndex()==2?otherSource.getText().trim():"";
            SatuSehatMedicationStatementPayload.validate(selectedStatus,selectedMode,code.getText().trim(),display.getText().trim());
            SatuSehatMedicationStatementPayload.validateInformationSource(selectedSource);
            result=new Review(selectedStatus,selectedMode,code.getText().trim(),display.getText().trim(),selectedSource);
            dispose();
        }catch(IllegalArgumentException e){JOptionPane.showMessageDialog(this,e.getMessage(),"Tinjauan belum lengkap",JOptionPane.WARNING_MESSAGE);}
    }
    public Review result(){return result;}
}
