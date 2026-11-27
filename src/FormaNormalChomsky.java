import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Conversión de la gramática a Forma Normal de Chomsky (FNC).
 *
 * En la FNC toda producción tiene una de estas formas:
 *   A → B C   (exactamente dos no terminales)
 *   A → a     (exactamente un terminal)
 *
 * Pasos del algoritmo, en el orden visto en clase:
 *   1. START:     nuevo símbolo inicial S0 → Programa.
 *   2. ELIM-ε:    se eliminan las producciones A → ε agregando las variantes sin los símbolos anulables.
 *   3. UNITARIAS: se eliminan las producciones A → B copiando a A las producciones no unitarias de B.
 *   4. TERM:      en partes derechas de 2 o más símbolos, cada terminal a se sustituye por T_a, con T_a → a.
 *   5. BIN:       A → X1 X2 ... Xn (n > 2) se parte en A → X1 A_1, A_1 → X2 A_2, ..., A_k → Xn-1 Xn.
 *   6. LIMPIEZA:  se quitan los no terminales que ya no se alcanzan desde S0.
 *
 * La FNC genera el mismo lenguaje que la gramática LL(1). No se usa para el análisis LL(1);
 * es la forma que requieren algoritmos como CYK.
 */
public final class FormaNormalChomsky {

    public static final String INICIO = "S0";

    private final Gramatica gramatica;
    /** Producciones agrupadas por lado izquierdo (conjunto para no repetir partes derechas). */
    private Map<String, Set<List<String>>> reglas = new LinkedHashMap<>();
    private final Set<String> noTerminales = new LinkedHashSet<>();
    private final List<String> bitacora = new ArrayList<>();

    public FormaNormalChomsky(Gramatica gramatica) {
        this.gramatica = gramatica;
        for (Gramatica.Produccion p : gramatica.getProducciones()) {
            agregar(p.getIzquierda(), p.getDerecha());
        }
        registrar("Gramática LL(1) original");
        pasoInicio();
        pasoEliminarEpsilon();
        pasoUnitarias();
        pasoTerminales();
        pasoBinarizar();
        pasoLimpieza();
    }

    // ------------------------------------------------------------------
    // Pasos del algoritmo
    // ------------------------------------------------------------------
    private void pasoInicio() {
        Map<String, Set<List<String>>> nuevas = new LinkedHashMap<>();
        nuevas.put(INICIO, new LinkedHashSet<>());
        nuevas.get(INICIO).add(List.of(gramatica.getInicial()));
        nuevas.putAll(reglas);
        reglas = nuevas;
        noTerminales.add(INICIO);
        registrar("1. Nuevo símbolo inicial S0");
    }

    private void pasoTerminales() {
        Map<String, String> sustitutos = new LinkedHashMap<>();
        Map<String, Set<List<String>>> nuevas = new LinkedHashMap<>();
        for (Map.Entry<String, Set<List<String>>> e : reglas.entrySet()) {
            Set<List<String>> partes = new LinkedHashSet<>();
            for (List<String> der : e.getValue()) {
                if (der.size() < 2) {
                    partes.add(der);
                    continue;
                }
                List<String> nueva = new ArrayList<>();
                for (String s : der) {
                    nueva.add(esNoTerminal(s) ? s : sustitutos.computeIfAbsent(s, k -> "T_" + Gramatica.nombreToken(k)));
                }
                partes.add(nueva);
            }
            nuevas.put(e.getKey(), partes);
        }
        reglas = nuevas;
        for (Map.Entry<String, String> e : sustitutos.entrySet()) {
            agregar(e.getValue(), List.of(e.getKey()));
        }
        registrar("4. Terminales sustituidos por T_x (" + sustitutos.size() + " nuevos)");
    }

    private void pasoBinarizar() {
        Map<String, Set<List<String>>> nuevas = new LinkedHashMap<>();
        Map<String, Integer> contador = new LinkedHashMap<>();
        Map<List<String>, String> colas = new LinkedHashMap<>();   // la misma cola X2...Xn reutiliza su no terminal
        for (Map.Entry<String, Set<List<String>>> e : reglas.entrySet()) {
            String a = e.getKey();
            nuevas.computeIfAbsent(a, k -> new LinkedHashSet<>());
            for (List<String> der : e.getValue()) {
                if (der.size() <= 2) {
                    nuevas.get(a).add(der);
                    continue;
                }
                String izquierda = a;
                for (int i = 0; i < der.size() - 2; i++) {
                    List<String> cola = List.copyOf(der.subList(i + 1, der.size()));
                    String nuevo = colas.get(cola);
                    boolean existe = nuevo != null;
                    if (!existe) {
                        nuevo = a + "_" + contador.merge(a, 1, Integer::sum);
                        colas.put(cola, nuevo);
                        noTerminales.add(nuevo);
                    }
                    nuevas.computeIfAbsent(izquierda, k -> new LinkedHashSet<>()).add(List.of(der.get(i), nuevo));
                    if (existe) {
                        izquierda = null;   // el resto de la cola ya está definido
                        break;
                    }
                    izquierda = nuevo;
                }
                if (izquierda != null) {
                    nuevas.computeIfAbsent(izquierda, k -> new LinkedHashSet<>())
                          .add(List.of(der.get(der.size() - 2), der.get(der.size() - 1)));
                }
            }
        }
        reglas = nuevas;
        registrar("5. Partes derechas largas divididas en reglas binarias");
    }

    private void pasoEliminarEpsilon() {
        Set<String> anulables = new LinkedHashSet<>();
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (Map.Entry<String, Set<List<String>>> e : reglas.entrySet()) {
                if (anulables.contains(e.getKey())) {
                    continue;
                }
                for (List<String> der : e.getValue()) {
                    if (anulables.containsAll(der)) {      // incluye der vacía (A → ε)
                        anulables.add(e.getKey());
                        cambio = true;
                        break;
                    }
                }
            }
        }
        Map<String, Set<List<String>>> nuevas = new LinkedHashMap<>();
        for (Map.Entry<String, Set<List<String>>> e : reglas.entrySet()) {
            Set<List<String>> variantes = new LinkedHashSet<>();
            for (List<String> der : e.getValue()) {
                agregarVariantes(der, 0, new ArrayList<>(), anulables, variantes);
            }
            variantes.removeIf(List::isEmpty);
            variantes.removeIf(der -> der.size() == 1 && der.get(0).equals(e.getKey()));
            nuevas.put(e.getKey(), variantes);
        }
        reglas = nuevas;
        registrar("2. Producciones ε eliminadas (" + anulables.size() + " no terminales anulables)");
    }

    /** Genera todas las versiones de der omitiendo o conservando cada símbolo anulable. */
    private static void agregarVariantes(List<String> der, int i, List<String> parcial,
                                         Set<String> anulables, Set<List<String>> salida) {
        if (i == der.size()) {
            salida.add(new ArrayList<>(parcial));
            return;
        }
        String s = der.get(i);
        parcial.add(s);
        agregarVariantes(der, i + 1, parcial, anulables, salida);
        parcial.remove(parcial.size() - 1);
        if (anulables.contains(s)) {
            agregarVariantes(der, i + 1, parcial, anulables, salida);
        }
    }

    private void pasoUnitarias() {
        Map<String, Set<List<String>>> nuevas = new LinkedHashMap<>();
        for (String a : reglas.keySet()) {
            // Cierre unitario: todos los B tales que A ⇒* B usando solo producciones A → B.
            Set<String> alcanzados = new LinkedHashSet<>();
            List<String> pendientes = new ArrayList<>(List.of(a));
            while (!pendientes.isEmpty()) {
                String b = pendientes.remove(pendientes.size() - 1);
                if (!alcanzados.add(b)) {
                    continue;
                }
                for (List<String> der : reglas.getOrDefault(b, Set.of())) {
                    if (esUnitaria(der)) {
                        pendientes.add(der.get(0));
                    }
                }
            }
            Set<List<String>> resultado = new LinkedHashSet<>();
            for (String b : alcanzados) {
                for (List<String> der : reglas.getOrDefault(b, Set.of())) {
                    if (!esUnitaria(der)) {
                        resultado.add(der);
                    }
                }
            }
            nuevas.put(a, resultado);
        }
        reglas = nuevas;
        registrar("3. Producciones unitarias A → B eliminadas");
    }

    private void pasoLimpieza() {
        Set<String> alcanzables = new LinkedHashSet<>();
        List<String> pendientes = new ArrayList<>(List.of(INICIO));
        while (!pendientes.isEmpty()) {
            String a = pendientes.remove(pendientes.size() - 1);
            if (!alcanzables.add(a)) {
                continue;
            }
            for (List<String> der : reglas.getOrDefault(a, Set.of())) {
                for (String s : der) {
                    if (esNoTerminal(s)) {
                        pendientes.add(s);
                    }
                }
            }
        }
        reglas.keySet().retainAll(alcanzables);
        registrar("6. No terminales inalcanzables eliminados");
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------
    private void agregar(String izquierda, List<String> derecha) {
        noTerminales.add(izquierda);
        reglas.computeIfAbsent(izquierda, k -> new LinkedHashSet<>()).add(new ArrayList<>(derecha));
    }

    private boolean esNoTerminal(String s) {
        return noTerminales.contains(s);
    }

    private boolean esUnitaria(List<String> der) {
        return der.size() == 1 && esNoTerminal(der.get(0));
    }

    private void registrar(String paso) {
        bitacora.add(String.format("%-62s %4d no terminales, %4d producciones", paso, reglas.size(), contarProducciones()));
    }

    public int contarProducciones() {
        int n = 0;
        for (Set<List<String>> partes : reglas.values()) {
            n += partes.size();
        }
        return n;
    }

    public int contarNoTerminales() {
        return reglas.size();
    }

    /** Verifica que cada producción sea A → B C o A → a. Devuelve la lista de las que no cumplen. */
    public List<String> verificar() {
        List<String> incorrectas = new ArrayList<>();
        for (Map.Entry<String, Set<List<String>>> e : reglas.entrySet()) {
            for (List<String> der : e.getValue()) {
                boolean binaria = der.size() == 2 && esNoTerminal(der.get(0)) && esNoTerminal(der.get(1));
                boolean terminal = der.size() == 1 && !esNoTerminal(der.get(0));
                if (!binaria && !terminal) {
                    incorrectas.add(e.getKey() + " → " + String.join(" ", der));
                }
            }
        }
        return incorrectas;
    }

    /** Reglas de la FNC (lado izquierdo → partes derechas). */
    public Map<String, Set<List<String>>> getReglas() {
        return reglas;
    }

    public void imprimir(PrintStream salida) {
        salida.println(" FORMA NORMAL DE CHOMSKY (A → B C  |  A → a)");
        salida.println(" Pasos de la conversión:");
        for (String paso : bitacora) {
            salida.println("   " + paso);
        }
        List<String> incorrectas = verificar();
        salida.println(incorrectas.isEmpty()
                ? " Verificación: todas las producciones cumplen la FNC."
                : " Verificación: " + incorrectas.size() + " producciones NO cumplen la FNC: " + incorrectas);
        salida.println();
        for (Map.Entry<String, Set<List<String>>> e : reglas.entrySet()) {
            List<String> alternativas = new ArrayList<>();
            for (List<String> der : e.getValue()) {
                alternativas.add(String.join(" ", der));
            }
            salida.printf(" %-22s → %s%n", e.getKey(), String.join(" | ", alternativas));
        }
    }
}
