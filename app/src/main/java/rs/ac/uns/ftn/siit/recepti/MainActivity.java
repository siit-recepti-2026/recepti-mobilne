package rs.ac.uns.ftn.siit.recepti;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Objects;

import rs.ac.uns.ftn.siit.recepti.data.model.StanjeSesije;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.ui.nalog.PrijavaFragment;

public class MainActivity extends AppCompatActivity {
    private static final String POSLE_PRIJAVE = "odredistePoslePrijave";

    private SesijaKorisnika sesija;
    private NavController navigacija;
    private MaterialToolbar toolbar;
    private int odredistePoslePrijave;
    private String prethodniKorisnik;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        sesija = SesijaKorisnika.getInstance(this);
        prethodniKorisnik = sesija.getKorisnikId();
        if (savedInstanceState != null) {
            odredistePoslePrijave = savedInstanceState.getInt(POSLE_PRIJAVE);
        }

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHost == null) {
            throw new IllegalStateException("Nedostaje graf navigacije");
        }
        navigacija = navHost.getNavController();
        toolbar = findViewById(R.id.toolbar);
        BottomNavigationView donjaNavigacija = findViewById(R.id.donja_navigacija);

        AppBarConfiguration konfiguracija = new AppBarConfiguration.Builder(
                R.id.pocetnaFragment,
                R.id.pretragaFragment,
                R.id.mapaFragment,
                R.id.namirniceFragment,
                R.id.profilFragment
        ).build();
        NavigationUI.setupWithNavController(toolbar, navigacija, konfiguracija);
        NavigationUI.setupWithNavController(donjaNavigacija, navigacija);

        donjaNavigacija.setOnItemSelectedListener(this::izaberiDonjuStavku);
        donjaNavigacija.setOnItemReselectedListener(this::izaberiDonjuStavku);
        toolbar.setOnMenuItemClickListener(stavka -> {
            if (stavka.getItemId() == R.id.meni_odjava) {
                sesija.odjavi();
                return true;
            }
            if (proveriPristup(stavka.getItemId())) {
                navigacija.navigate(stavka.getItemId(), null,
                        new NavOptions.Builder().setLaunchSingleTop(true).build());
            }
            return true;
        });
        navigacija.addOnDestinationChangedListener((controller, odrediste, argumenti) -> {
            if (odrediste.getId() != R.id.prijavaFragment && odrediste.getId() != R.id.registracijaFragment
                    && proveriPristup(odrediste.getId())) {
                odredistePoslePrijave = 0;
            }
        });
        navHost.getChildFragmentManager().setFragmentResultListener(PrijavaFragment.REZULTAT, this,
                (zahtev, rezultat) -> {
                    String akcija = rezultat.getString(PrijavaFragment.AKCIJA);
                    if (PrijavaFragment.AKCIJA_REGISTRACIJA.equals(akcija)
                            && trenutnoOdrediste() == R.id.prijavaFragment) {
                        navigacija.navigate(R.id.registracijaFragment);
                    } else if (PrijavaFragment.AKCIJA_PRIJAVLJEN.equals(akcija)) {
                        sesija.osvezi();
                    }
                });
        sesija.getStanje().observe(this, this::promenjenaSesija);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(POSLE_PRIJAVE, odredistePoslePrijave);
        super.onSaveInstanceState(outState);
    }

    private boolean izaberiDonjuStavku(MenuItem stavka) {
        int id = stavka.getItemId();
        if (!proveriPristup(id)) {
            return false;
        }
        if (id == R.id.pocetnaFragment) {
            otvoriPocetnu();
            return true;
        }
        if (trenutnoOdrediste() == R.id.prijavaFragment
                || trenutnoOdrediste() == R.id.registracijaFragment) {
            // Napuštanje prijave ne treba da sačuva ekran za sledeći izbor kartice.
            otvoriPocetnu();
        }
        return NavigationUI.onNavDestinationSelected(stavka, navigacija);
    }

    private boolean traziPrijavu(int odrediste) {
        return odrediste == R.id.profilFragment
                || odrediste == R.id.namirniceFragment
                || odrediste == R.id.kupovinaFragment
                || odrediste == R.id.notifikacijeFragment
                || odrediste == R.id.administracijaFragment;
    }

    private boolean proveriPristup(int odrediste) {
        if (traziPrijavu(odrediste) && !sesija.jePrijavljen()) {
            odredistePoslePrijave = odrediste;
            if (trenutnoOdrediste() != R.id.prijavaFragment) {
                navigacija.navigate(R.id.prijavaFragment, null,
                        new NavOptions.Builder()
                                .setPopUpTo(R.id.pocetnaFragment, false)
                                .setLaunchSingleTop(true).build());
            }
            return false;
        }
        if (odrediste == R.id.administracijaFragment && !sesija.jeAdmin()) {
            if (trenutnoOdrediste() == odrediste) {
                otvoriPocetnu();
            }
            return false;
        }
        return true;
    }

    private void promenjenaSesija(StanjeSesije stanje) {
        toolbar.getMenu().findItem(R.id.administracijaFragment).setVisible(sesija.jeAdmin());
        toolbar.getMenu().findItem(R.id.prijavaFragment).setVisible(!sesija.jePrijavljen());
        toolbar.getMenu().findItem(R.id.meni_odjava).setVisible(sesija.jePrijavljen());

        String uid = stanje.getKorisnikId();
        if (prethodniKorisnik != null && !Objects.equals(prethodniKorisnik, uid)) {
            // Sačuvani ekrani iz prethodne sesije ne prelaze na drugi nalog.
            navigacija.clearBackStack(R.id.namirniceFragment);
            navigacija.clearBackStack(R.id.profilFragment);
            navigacija.clearBackStack(R.id.notifikacijeFragment);
            navigacija.clearBackStack(R.id.kupovinaFragment);
            navigacija.clearBackStack(R.id.administracijaFragment);
            if (uid != null && traziPrijavu(trenutnoOdrediste())) {
                otvoriPocetnu();
            }
        }
        prethodniKorisnik = uid;

        if (trenutnoOdrediste() == R.id.prijavaFragment && sesija.jePrijavljen()) {
            int cilj = odredistePoslePrijave;
            odredistePoslePrijave = 0;
            if (cilj == 0 || (cilj == R.id.administracijaFragment && !sesija.jeAdmin())) {
                cilj = R.id.pocetnaFragment;
            }
            navigacija.navigate(cilj, null, new NavOptions.Builder()
                    .setPopUpTo(R.id.prijavaFragment, true)
                    .setLaunchSingleTop(true).build());
        } else {
            proveriPristup(trenutnoOdrediste());
        }
    }

    private int trenutnoOdrediste() {
        NavDestination odrediste = navigacija.getCurrentDestination();
        return odrediste == null ? 0 : odrediste.getId();
    }

    private void otvoriPocetnu() {
        navigacija.navigate(R.id.pocetnaFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.pocetnaFragment, false)
                        .setLaunchSingleTop(true).build());
    }
}
