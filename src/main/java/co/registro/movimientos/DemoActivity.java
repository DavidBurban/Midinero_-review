package co.registro.movimientos;

import android.app.Activity;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.NumberFormat;
import java.util.Locale;

/** A session-only fictional example. No real app classes, accounts, permissions or files are read. */
public final class DemoActivity extends Activity {
    private SQLiteDatabase demo;
    private TextView resumen;
    private static final long GASTO_SIMULADO=12_000_00L;

    @Override protected void onCreate(Bundle estado) {
        super.onCreate(null);
        demo=SQLiteDatabase.create(null);
        demo.execSQL("CREATE TABLE ejemplo(id INTEGER PRIMARY KEY,concepto TEXT NOT NULL, importe INTEGER NOT NULL)");
        demo.execSQL("INSERT INTO ejemplo(concepto,importe) VALUES('Ingreso ficticio de práctica',25000000)");
        demo.execSQL("INSERT INTO ejemplo(concepto,importe) VALUES('Transporte ficticio',-1600000)");
        ScrollView scroll=new ScrollView(this);
        LinearLayout caja=new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        int p=Math.round(20*getResources().getDisplayMetrics().density);
        caja.setPadding(p,p,p,p);
        TextView titulo=new TextView(this);titulo.setText("Demostración aislada");titulo.setTextSize(26);
        titulo.setAccessibilityHeading(true);caja.addView(titulo);
        TextView indicacion=new TextView(this);indicacion.setTextSize(17);
        indicacion.setText("Solo datos ficticios. No abre tus cuentas, avisos, voz ni movimientos reales. Se borra al salir.");
        caja.addView(indicacion);
        resumen=new TextView(this);resumen.setTextSize(18);
        resumen.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);caja.addView(resumen);
        Button simular=new Button(this);simular.setAllCaps(false);simular.setText("Simular un almuerzo de $12.000");caja.addView(simular);
        simular.setOnClickListener(v->{
            demo.execSQL("INSERT INTO ejemplo(concepto,importe) VALUES(?,?)",new Object[]{"Almuerzo ficticio", -GASTO_SIMULADO});
            mostrar();
        });
        Button salida=new Button(this);salida.setAllCaps(false);salida.setText("Salir y borrar la demostración");
        salida.setOnClickListener(v->finish());caja.addView(salida);
        scroll.addView(caja);setContentView(scroll);mostrar();
    }

    private void mostrar(){
        try (Cursor c=demo.rawQuery("SELECT COALESCE(SUM(importe),0),COUNT(*) FROM ejemplo",null)) {
            if(!c.moveToFirst()) return;
            NumberFormat f=NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));
            resumen.setText("Saldo ficticio: COP "+f.format(c.getLong(0)/100)+"\nEjemplos: "+c.getInt(1));
        }
    }
    @Override protected void onDestroy(){
        if(demo!=null){demo.close();demo=null;}
        super.onDestroy();
    }
}
