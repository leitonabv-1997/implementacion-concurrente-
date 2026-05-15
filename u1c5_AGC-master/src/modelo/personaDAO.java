package modelo;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

// Definición de la clase pública "personaDAO"
// Se encarga de la persistencia de datos (lectura/escritura de archivos CSV)
public class personaDAO {

	// Mecanismo de bloqueo estático para evitar conflictos de acceso al archivo por múltiples hilos
	private static final Lock fileLock = new ReentrantLock();

	// Declaración de atributos privados de la clase "personaDAO"
	private File archivo; // Archivo donde se almacenarán los datos de los contactos
	private persona persona; // Objeto "persona" que se gestionará

	// Constructor público de la clase "personaDAO" que recibe un objeto "persona"
	// como parámetro
	public personaDAO(persona persona) {
		this.persona = persona; // Asigna el objeto "persona" recibido al atributo de la clase
		archivo = new File("c:/gestionContactos"); // Establece la ruta donde se alojará el archivo
		// Llama al método para preparar el archivo
		prepararArchivo();
	}

	// Método privado para gestionar el archivo utilizando la clase File
	private void prepararArchivo() {
		// Verifica si el directorio existe
		if (!archivo.exists()) { // Si el directorio no existe, se crea
			archivo.mkdir();
		}

		// Accede al archivo "datosContactos.csv" dentro del directorio especificado
		archivo = new File(archivo.getAbsolutePath(), "datosContactos.csv");
		// Verifica si el archivo existe
		if (!archivo.exists()) { // Si el archivo no existe, se crea
			try {
				archivo.createNewFile();
				// Prepara el encabezado para el archivo de csv
				String encabezado = String.format("%s;%s;%s;%s;%s", "NOMBRE", "TELEFONO", "EMAIL", "CATEGORIA",
						"FAVORITO");
				escribir(encabezado);
			} catch (IOException e) {
				// Maneja la excepción de entrada/salida
				e.printStackTrace();
			}
		}
	}

	// Método privado para escribir una línea de texto en el archivo
	private void escribir(String texto) {
		// Sincronización para evitar conflictos cuando múltiples hilos escriben
		synchronized (personaDAO.class) {
			// Prepara el archivo para escribir en la última línea
			FileWriter escribir;
			try {
				escribir = new FileWriter(archivo.getAbsolutePath(), true);
				escribir.write(texto + "\n"); // Escribe los datos del contacto en el archivo
				// Cierra el archivo
				escribir.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}

	// Método público para escribir en el archivo
	public boolean escribirArchivo() {
		fileLock.lock(); // Mecanismo de bloqueo de recursos
		try {
			escribir(persona.datosContacto());
			return true; // Retorna true si la escritura fue exitosa
		} finally {
			fileLock.unlock(); // Libera el bloqueo
		}
	}

	// Método público para leer los datos del archivo
	public List<persona> leerArchivo() throws IOException {
		fileLock.lock();
		try {
			// Cadena que contendrá toda la data del archivo
			String contactos = "";
			// Abre el archivo para leer
			FileReader leer = new FileReader(archivo.getAbsolutePath());
			int c;
			while ((c = leer.read()) != -1) { // Lee hasta la última línea del archivo
				contactos += String.valueOf((char) c);
			}
			// Separa cada contacto por salto de línea
			String[] datos = contactos.split("\n");
			// Crea una lista que almacenará cada persona encontrada
			List<persona> personas = new ArrayList<>();
			// Recorre cada contacto (empieza desde 1 para saltar el encabezado)
			for (int i = 1; i < datos.length; i++) {
				String contacto = datos[i].trim();
				if (contacto.isEmpty())
					continue; // Salta líneas vacías
				String[] campos = contacto.split(";");
				if (campos.length < 5)
					continue; // Salta líneas incompletas
				// Crea una instancia de persona
				persona p = new persona();
				p.setNombre(campos[0]); // Asigna el nombre
				p.setTelefono(campos[1]); // Asigna el teléfono
				p.setEmail(campos[2]); // Asigna el email
				p.setCategoria(campos[3]); // Asigna la categoría
				p.setFavorito(Boolean.parseBoolean(campos[4])); // Asigna si es favorito
				// Añade cada persona a la lista
				personas.add(p);
			}
			// Cierra el archivo
			leer.close();
			// Retorna la lista de personas
			return personas;
		} finally {
			fileLock.unlock();
		}
	}

	// Método público para guardar los contactos modificados o eliminados
	// Reescribe completamente el archivo con el encabezado y los datos actualizados
	public void actualizarContactos(List<persona> personas) throws IOException {
		fileLock.lock();
		try {
			// Borra el archivo existente
			archivo.delete();
			// Recrea el archivo con encabezado
			archivo.createNewFile();
			String encabezado = String.format("%s;%s;%s;%s;%s", "NOMBRE", "TELEFONO", "EMAIL", "CATEGORIA", "FAVORITO");
			escribir(encabezado);
			// Escribe cada contacto en el archivo
			for (persona p : personas) {
				escribir(p.datosContacto());
			}
		} finally {
			fileLock.unlock();
		}
	}

	// Método público para exportar los contactos a un archivo CSV en una ruta
	// personalizada
	// Se utiliza cuando el usuario elige "Exportar CSV" y selecciona un destino con
	// JFileChooser
	public static boolean exportarCSV(String rutaDestino, List<persona> personas) {
		synchronized (personaDAO.class) {
			try {
				FileWriter writer = new FileWriter(rutaDestino);
				// Escribe el encabezado del CSV
				writer.write("NOMBRE;TELEFONO;EMAIL;CATEGORIA;FAVORITO\n");
				// Escribe cada contacto
				for (persona p : personas) {
					writer.write(p.datosContacto() + "\n");
				}
				writer.close();
				return true;
			} catch (IOException e) {
				e.printStackTrace();
				return false;
			}
		}
	}

	// Método público para contar los contactos agrupados por categoría
	// Retorna un mapa con la categoría como clave y la cantidad como valor
	public static Map<String, Integer> contarPorCategoria(List<persona> personas) {
		Map<String, Integer> conteo = new HashMap<>();
		for (persona p : personas) {
			String cat = p.getCategoria();
			conteo.put(cat, conteo.getOrDefault(cat, 0) + 1);
		}
		return conteo;
	}

	// Método público para contar los contactos marcados como favoritos
	public static int contarFavoritos(List<persona> personas) {
		int count = 0;
		for (persona p : personas) {
			if (p.isFavorito()) {
				count++;
			}
		}
		return count;
	}
}
