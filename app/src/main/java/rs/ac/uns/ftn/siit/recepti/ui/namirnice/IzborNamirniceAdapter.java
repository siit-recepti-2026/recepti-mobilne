package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;

public class IzborNamirniceAdapter
        extends RecyclerView.Adapter<IzborNamirniceAdapter.NamirnicaViewHolder> {

    public interface NaIzbor {
        void izabrana(Namirnica namirnica);
    }

    private final NaIzbor naIzbor;
    private List<Namirnica> namirnice = new ArrayList<>();

    public IzborNamirniceAdapter(NaIzbor naIzbor) {
        this.naIzbor = naIzbor;
    }

    public void postaviNamirnice(List<Namirnica> nove) {
        namirnice = nove;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NamirnicaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View red = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_izbor_namirnice, parent, false);
        return new NamirnicaViewHolder(red);
    }

    @Override
    public void onBindViewHolder(@NonNull NamirnicaViewHolder holder, int position) {
        Namirnica namirnica = namirnice.get(position);
        holder.prikazi(namirnica);
        holder.itemView.setOnClickListener(v -> naIzbor.izabrana(namirnica));
    }

    @Override
    public int getItemCount() {
        return namirnice.size();
    }

    static class NamirnicaViewHolder extends RecyclerView.ViewHolder {

        private final TextView tekstNaziv;
        private final TextView tekstJedinica;
        private final ColorStateList obicnaBoja;

        NamirnicaViewHolder(@NonNull View itemView) {
            super(itemView);
            tekstNaziv = itemView.findViewById(R.id.tekstNaziv);
            tekstJedinica = itemView.findViewById(R.id.tekstJedinica);
            obicnaBoja = tekstNaziv.getTextColors();
        }

        void prikazi(Namirnica namirnica) {
            Context context = itemView.getContext();
            if (namirnica.getBrend() == null) {
                tekstNaziv.setText(namirnica.getNaziv());
            } else {
                tekstNaziv.setText(context.getString(R.string.izbor_namirnice_naziv_i_brend,
                        namirnica.getNaziv(), namirnica.getBrend()));
            }
            if (namirnica.jeBrendirana()) {
                tekstNaziv.setTextColor(bojaBrenda(context, namirnica.getBojaTeksta()));
            } else {
                tekstNaziv.setTextColor(obicnaBoja);
            }
            tekstJedinica.setText(namirnica.getMernaJedinica().getOznakaResId());
        }

        private static int bojaBrenda(Context context, String boja) {
            if (boja != null) {
                try {
                    return Color.parseColor(boja);
                } catch (IllegalArgumentException e) {
                    // Neispravan zapis boje u bazi: koristi se podrazumevana boja ispod.
                }
            }
            return ContextCompat.getColor(context, R.color.brendirana_namirnica);
        }
    }
}