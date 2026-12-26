package rs.ac.uns.ftn.siit.recepti.ui.pretraga;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazBrenda;

// Spisak namirnica u kom moze da se oznaci vise njih.
public class DostupneNamirniceAdapter
        extends RecyclerView.Adapter<DostupneNamirniceAdapter.NamirnicaViewHolder> {

    private final Set<String> izabrane;
    private final Runnable naPromenu;
    private List<Namirnica> namirnice = new ArrayList<>();

    // Oznacavanje direktno menja skup izabrane.
    public DostupneNamirniceAdapter(Set<String> izabrane, Runnable naPromenu) {
        this.izabrane = izabrane;
        this.naPromenu = naPromenu;
    }

    // Vec izabrane idu na vrh, da se lako vidi sta je oznaceno.
    public void postaviNamirnice(List<Namirnica> nove) {
        namirnice = new ArrayList<>(nove);
        namirnice.sort((a, b) -> Boolean.compare(
                izabrane.contains(b.getId()), izabrane.contains(a.getId())));
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NamirnicaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new NamirnicaViewHolder((CheckBox) LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_dostupna_namirnica, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull NamirnicaViewHolder holder, int position) {
        Namirnica namirnica = namirnice.get(position);
        Context context = holder.polje.getContext();
        holder.polje.setText(namirnica.getBrend() == null ? namirnica.getNaziv()
                : context.getString(R.string.izbor_namirnice_naziv_i_brend,
                namirnica.getNaziv(), namirnica.getBrend()));
        PrikazBrenda.oboji(holder.polje, namirnica, holder.obicnaBoja);

        // Red se ponovo koristi, pa se stari slusac skida pre promene
        holder.polje.setOnCheckedChangeListener(null);
        holder.polje.setChecked(izabrane.contains(namirnica.getId()));
        holder.polje.setOnCheckedChangeListener((dugme, oznaceno) -> {
            if (oznaceno) {
                izabrane.add(namirnica.getId());
            } else {
                izabrane.remove(namirnica.getId());
            }
            naPromenu.run();
        });
    }

    @Override
    public int getItemCount() {
        return namirnice.size();
    }

    static class NamirnicaViewHolder extends RecyclerView.ViewHolder {

        private final CheckBox polje;
        private final ColorStateList obicnaBoja;

        NamirnicaViewHolder(@NonNull CheckBox polje) {
            super(polje);
            this.polje = polje;
            obicnaBoja = polje.getTextColors();
        }
    }
}