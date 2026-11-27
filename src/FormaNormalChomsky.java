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
 * Pasos del algoritmo, en este orden:
 *   1. INICIO:   nuevo símbolo inicial S0 → Programa.
 *   2. TERM:     en partes derechas de 2 o más símbolos, cada terminal a se sustituye por T_a, con T_a → a.
 *   3. BIN:      A → X1 X2 ... Xn (n > 2) se parte en A → X1 A_1, A_1 → X2 A_2, ..., A_k → Xn-1 Xn.
 *   4. ELIM-ε:   se eliminan las producciones A → ε agregando las variantes sin los símbolos anulables.
 *   5. UNITARIAS: se eliminan las producciones A → B copiando a A las producciones no unitarias de B.
 *   6. LIMPIEZA: se quitan los no terminales que ya no se alcanzan desde S0.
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
        pasoTerminales();
        pasoBinarizar();
        pasoEliminarEpsilon();
        pasoUnitarias();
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
        for (Set<List<String>> partes : reglas.values()) {
            for (List<String> der : partes) {
                if (der.size() < 2) {
                    continue;
                }
                for (int i = 0; i < der.size(); i++) {
                    String s = der.get(i);
                    if (!esNoTerminal(s)) {
                        String t = sustitutos.computeIfAbsent(s, k -> "T_" + Gramatica.nombreToken(k));
                        der.set(i, t);
                    }
                }
            }
        }
        for (Map.Entry<String, String> e : sustitutos.entrySet()) {
            agregar(e.getValue(), List.of(e.getKey()));
        }
        reconstruirConjuntos();
        registrar("2. Terminales sustituidos por T_x (" + sustitutos.size() + " nuevos)");
    }

    private void pasoBinarizar() {
        Map<String, Set<List<String>>> nuevas = new LinkedHashMap<>();
        Map<String, Integer> contador = new LinkedHashMap<>();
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
                    int n = contador.merge(a, 1, Integer::sum);
                    String nuevo = a + "_" + n;
                    noTerminales.add(nuevo);
                    nuevas.computeIfAbsent(izquierda, k -> new LinkedHashSet<>()).add(List.of(der.get(i), nuevo));
                    izquierda = nuevo;
                }
                nuevas.computeIfAbsent(izquierda, k -> new LinkedHashSet<>())
                      .add(List.of(der.get(der.size() - 2), der.get(der.size() - 1)));
            }
        }
        reglas = nuevas;
        registrar("3. Partes derechas largas divididas en reglas binarias");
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
        registrar("4. Producciones ε eliminadas (" + anulables.size() + " no terminales anulables)");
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
        registrar("5. Producciones unitarias A → B eliminadas");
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

    /** Las listas se modificaron en su lugar en el paso TERM; se reconstruyen los conjuntos. */
    private void reconstruirConjuntos() {
        Map<String, Set<List<String>>> nuevas = new LinkedHashMap<>();
        for (Map.Entry<String, Set<List<String>>> e : reglas.entrySet()) {
            nuevas.put(e.getKey(), new LinkedHashSet<>(e.getValue()));
        }
        reglas = nuevas;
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
