package controlador;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import vista.ventana;
import modelo.*;

/**
 * Controlador Optimizado: Maneja eventos e internacionalización.
 */
public class logica_ventana implements ActionListener, ListSelectionListener, ItemListener {

	private ventana delegado;
	private String nombres, email, telefono, categoria = "";
	private persona persona;
	private List<persona> contactos;
	private boolean favorito = false;
	private TableRowSorter<DefaultTableModel> sorter;
	private SwingWorker<Void, Void> searchWorker; // Hilo para búsqueda en segundo plano

	public logica_ventana(ventana delegado) {
		this.delegado = delegado;
		contactos = new ArrayList<>();
		sorter = new TableRowSorter<>(delegado.modeloTabla);
		delegado.tbl_contactos.setRowSorter(sorter);

		cargarContactosConProgreso();
		registrarListeners();
		configurarAtajosTeclado();

		delegado.actualizarTextos();
	}

	private void registrarListeners() {
		delegado.btn_add.addActionListener(this);
		delegado.btn_eliminar.addActionListener(this);
		delegado.btn_modificar.addActionListener(this);
		delegado.btn_exportar.addActionListener(this);
		delegado.btn_limpiar.addActionListener(this);

		delegado.tbl_contactos.getSelectionModel().addListSelectionListener(this);
		delegado.cmb_categoria.addItemListener(this);
		delegado.chb_favorito.addItemListener(this);
		delegado.cmb_idioma.addItemListener(this);

		delegado.menuModificar.addActionListener(this);
		delegado.menuEliminar.addActionListener(this);
		delegado.menuFavorito.addActionListener(this);

		delegado.txt_buscar.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				filtrarTabla();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				filtrarTabla();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				filtrarTabla();
			}
		});

		delegado.tbl_contactos.addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				mostrarMenuContextual(e);
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				mostrarMenuContextual(e);
			}
		});

		delegado.tabbedPane.addChangeListener(e -> {
			if (delegado.tabbedPane.getSelectedIndex() == 1)
				actualizarEstadisticas();
		});
	}

	private void inicializacionCampos() {
		nombres = delegado.txt_nombres.getText().trim();
		email = delegado.txt_email.getText().trim();
		telefono = delegado.txt_telefono.getText().trim();
	}

	private void configurarAtajosTeclado() {
		JComponent rp = delegado.getRootPane();
		rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
				.put(KeyStroke.getKeyStroke(KeyEvent.VK_N, KeyEvent.CTRL_DOWN_MASK), "clear");
		rp.getActionMap().put("clear", new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent e) {
				limpiarCampos();
			}
		});

		rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
				.put(KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK), "save");
		rp.getActionMap().put("save", new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent e) {
				agregarContacto();
			}
		});

		rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
				.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK), "find");
		rp.getActionMap().put("find", new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent e) {
				delegado.txt_buscar.requestFocus();
			}
		});
	}

	private void cargarContactosConProgreso() {
		delegado.progressBar.setValue(0);
		delegado.progressBar.setString(delegado.bundle.getString("label.loading"));

		new SwingWorker<List<persona>, Integer>() {
			@Override
			protected List<persona> doInBackground() throws Exception {
				publish(30);
				Thread.sleep(200);
				List<persona> data = new personaDAO(new persona()).leerArchivo();
				publish(80);
				Thread.sleep(200);
				return data;
			}

			@Override
			protected void process(List<Integer> chunks) {
				delegado.progressBar.setValue(chunks.get(chunks.size() - 1));
			}

			@Override
			protected void done() {
				try {
					contactos = get();
					actualizarTabla();
					delegado.progressBar.setValue(100);
					delegado.progressBar.setString(delegado.bundle.getString("label.ready"));
				} catch (Exception ex) {
					JOptionPane.showMessageDialog(delegado, "Error: " + ex.getMessage());
				}
			}
		}.execute();
	}

	private void actualizarTabla() {
		delegado.modeloTabla.setRowCount(0);
		for (persona p : contactos) {
			Object[] f = { p.getNombre(), p.getTelefono(), p.getEmail(), p.getCategoria(), p.isFavorito() };
			delegado.modeloTabla.addRow(f);
		}
	}

	private void filtrarTabla() {
		String q = delegado.txt_buscar.getText().trim();
		// Búsqueda en segundo plano: Cancelar búsqueda anterior si existe
		if (searchWorker != null && !searchWorker.isDone()) {
			searchWorker.cancel(true);
		}
		
		searchWorker = new SwingWorker<Void, Void>() {
			@Override
			protected Void doInBackground() throws Exception {
				Thread.sleep(300); // Debounce para no congelar si el usuario escribe muy rápido
				return null;
			}

			@Override
			protected void done() {
				if (!isCancelled()) {
					RowFilter<DefaultTableModel, Object> rf = null;
					if (!q.isEmpty()) {
						rf = RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q), 0);
					}
					sorter.setRowFilter(rf);
				}
			}
		};
		searchWorker.execute();
	}

	private void agregarContacto() {
		inicializacionCampos();
		if (nombres.isEmpty() || telefono.isEmpty() || email.isEmpty()) {
			JOptionPane.showMessageDialog(delegado, delegado.bundle.getString("msg.fill_fields"));
			return;
		}
		if (categoria.isEmpty() || categoria.equals(delegado.bundle.getString("cat.default"))) {
			JOptionPane.showMessageDialog(delegado, delegado.bundle.getString("msg.choose_cat"));
			return;
		}

		delegado.progressBar.setIndeterminate(true);
		delegado.btn_add.setEnabled(false);

		// Validación de contactos en segundo plano
		new SwingWorker<Boolean, Void>() {
			@Override
			protected Boolean doInBackground() throws Exception {
				Thread.sleep(200); // Simulación de carga
				for (persona p : contactos) {
					if (p.getNombre().equalsIgnoreCase(nombres) || p.getEmail().equalsIgnoreCase(email)) {
						return false; // Evitar datos duplicados
					}
				}
				persona = new persona(nombres, telefono, email, categoria, favorito);
				new personaDAO(persona).escribirArchivo();
				return true;
			}

			@Override
			protected void done() {
				delegado.progressBar.setIndeterminate(false);
				delegado.btn_add.setEnabled(true);
				try {
					if (get()) {
						limpiarCampos();
						mostrarNotificacion(delegado.bundle.getString("msg.registered"));
					} else {
						JOptionPane.showMessageDialog(delegado, "Error: El contacto ya está registrado.");
					}
				} catch (Exception ex) {
					ex.printStackTrace();
				}
			}
		}.execute();
	}

	private void eliminarContacto() {
		int row = delegado.tbl_contactos.getSelectedRow();
		if (row == -1) {
			JOptionPane.showMessageDialog(delegado, delegado.bundle.getString("msg.select_delete"));
			return;
		}
		int modelRow = delegado.tbl_contactos.convertRowIndexToModel(row);
		String name = contactos.get(modelRow).getNombre();
		String confirmTitle = delegado.bundle.getString("button.delete");
		String msg = MessageFormat.format(delegado.bundle.getString("msg.confirm_delete"), name);

		if (JOptionPane.showConfirmDialog(delegado, msg, confirmTitle,
				JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
			contactos.remove(modelRow);
			try {
				new personaDAO(new persona()).actualizarContactos(contactos);
				recargarSilencioso();
				limpiarCampos();
				mostrarNotificacion(delegado.bundle.getString("msg.deleted"));
			} catch (IOException ex) {
				ex.printStackTrace();
			}
		}
	}

	private void modificarContacto() {
		int row = delegado.tbl_contactos.getSelectedRow();
		if (row == -1) {
			JOptionPane.showMessageDialog(delegado, delegado.bundle.getString("msg.select_edit"));
			return;
		}
		inicializacionCampos();
		if (nombres.isEmpty() || telefono.isEmpty() || email.isEmpty()
				|| categoria.equals(delegado.bundle.getString("cat.default"))) {
			JOptionPane.showMessageDialog(delegado, delegado.bundle.getString("msg.fill_fields"));
			return;
		}
		int modelRow = delegado.tbl_contactos.convertRowIndexToModel(row);
		if (JOptionPane.showConfirmDialog(delegado, delegado.bundle.getString("msg.confirm_edit"),
				delegado.bundle.getString("button.edit"), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
			persona p = contactos.get(modelRow);
			p.setNombre(nombres);
			p.setTelefono(telefono);
			p.setEmail(email);
			p.setCategoria(categoria);
			p.setFavorito(favorito);
			try {
				new personaDAO(new persona()).actualizarContactos(contactos);
				recargarSilencioso();
				limpiarCampos();
				mostrarNotificacion(delegado.bundle.getString("msg.edited"));
			} catch (IOException ex) {
				ex.printStackTrace();
			}
		}
	}

	private void toggleFavorito() {
		int row = delegado.tbl_contactos.getSelectedRow();
		if (row == -1)
			return;
		int modelRow = delegado.tbl_contactos.convertRowIndexToModel(row);
		persona p = contactos.get(modelRow);
		p.setFavorito(!p.isFavorito());
		try {
			new personaDAO(new persona()).actualizarContactos(contactos);
			recargarSilencioso();
			String key = p.isFavorito() ? "msg.fav_marked" : "msg.fav_unmarked";
			JOptionPane.showMessageDialog(delegado, delegado.bundle.getString(key));
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private void exportarCSV() {
		if (contactos.isEmpty()) {
			JOptionPane.showMessageDialog(delegado, delegado.bundle.getString("msg.no_contacts"));
			return;
		}
		JFileChooser fc = new JFileChooser();
		fc.setFileFilter(new FileNameExtensionFilter("CSV (*.csv)", "csv"));
		if (fc.showSaveDialog(delegado) == JFileChooser.APPROVE_OPTION) {
			String path = fc.getSelectedFile().getAbsolutePath();
			if (!path.toLowerCase().endsWith(".csv"))
				path += ".csv";
			
			delegado.progressBar.setIndeterminate(true);
			delegado.progressBar.setString(delegado.bundle.getString("label.exporting"));
			delegado.btn_exportar.setEnabled(false);

			// Copia para evitar ConcurrentModificationException si el usuario borra un contacto mientras se exporta
			List<persona> copiaContactos = new ArrayList<>(contactos);

			// Exportación de contactos con hilos múltiples
			new SwingWorker<Boolean, Void>() {
				@Override
				protected Boolean doInBackground() throws Exception {
					return personaDAO.exportarCSV(path, copiaContactos);
				}

				@Override
				protected void done() {
					delegado.progressBar.setIndeterminate(false);
					delegado.progressBar.setString(delegado.bundle.getString("label.ready"));
					delegado.btn_exportar.setEnabled(true);
					try {
						if (get()) {
							mostrarNotificacion("Exportación completada a: " + fc.getSelectedFile().getName());
						} else {
							JOptionPane.showMessageDialog(delegado, delegado.bundle.getString("msg.export_error"));
						}
					} catch (Exception ex) {
						ex.printStackTrace();
					}
				}
			}.execute();
		}
	}

	private void recargarSilencioso() {
		try {
			contactos = new personaDAO(new persona()).leerArchivo();
			actualizarTabla();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private void actualizarEstadisticas() {
		int total = contactos.size();
		int favs = personaDAO.contarFavoritos(contactos);
		Map<String, Integer> map = personaDAO.contarPorCategoria(contactos);

		delegado.lbl_totalContactos.setText(String.valueOf(total));
		delegado.lbl_favoritos.setText(String.valueOf(favs));
		delegado.lbl_familia.setText(String.valueOf(
				map.getOrDefault("Familia", 0) + map.getOrDefault("Family", 0) + map.getOrDefault("Famille", 0)));
		delegado.lbl_amigos.setText(String
				.valueOf(map.getOrDefault("Amigos", 0) + map.getOrDefault("Friends", 0) + map.getOrDefault("Amis", 0)));
		delegado.lbl_trabajo.setText(String.valueOf(
				map.getOrDefault("Trabajo", 0) + map.getOrDefault("Work", 0) + map.getOrDefault("Travail", 0)));

		String perc = total > 0 ? String.format("%.1f%%", (favs * 100.0 / total)) : "0%";
		delegado.lbl_porcentajeFavoritos.setText(perc);
	}

	private void limpiarCampos() {
		delegado.txt_nombres.setText("");
		delegado.txt_telefono.setText("");
		delegado.txt_email.setText("");
		delegado.chb_favorito.setSelected(false);
		delegado.cmb_categoria.setSelectedIndex(0);
		recargarSilencioso();
	}

	// Notificaciones en la interfaz gráfica mediante subprocesos
	private void mostrarNotificacion(String mensaje) {
		new Thread(() -> {
			SwingUtilities.invokeLater(() -> delegado.lbl_notificacion.setText(mensaje));
			try {
				Thread.sleep(3500); // Muestra la notificación por 3.5 segundos
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			SwingUtilities.invokeLater(() -> {
				// Solo borrar si el mensaje sigue siendo el mismo (evita borrar una notificación nueva)
				if (delegado.lbl_notificacion.getText().equals(mensaje)) {
					delegado.lbl_notificacion.setText("");
				}
			});
		}).start();
	}

	private void mostrarMenuContextual(MouseEvent e) {
		if (e.isPopupTrigger()) {
			int r = delegado.tbl_contactos.rowAtPoint(e.getPoint());
			if (r >= 0) {
				delegado.tbl_contactos.setRowSelectionInterval(r, r);
				delegado.popupMenu.show(delegado.tbl_contactos, e.getX(), e.getY());
			}
		}
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		Object s = e.getSource();
		if (s == delegado.btn_add)
			agregarContacto();
		else if (s == delegado.btn_eliminar || s == delegado.menuEliminar)
			eliminarContacto();
		else if (s == delegado.btn_modificar || s == delegado.menuModificar)
			modificarContacto();
		else if (s == delegado.btn_exportar)
			exportarCSV();
		else if (s == delegado.btn_limpiar)
			limpiarCampos();
		else if (s == delegado.menuFavorito)
			toggleFavorito();
	}

	@Override
	public void valueChanged(ListSelectionEvent e) {
		if (e.getValueIsAdjusting())
			return;
		int r = delegado.tbl_contactos.getSelectedRow();
		if (r != -1) {
			persona p = contactos.get(delegado.tbl_contactos.convertRowIndexToModel(r));
			delegado.txt_nombres.setText(p.getNombre());
			delegado.txt_telefono.setText(p.getTelefono());
			delegado.txt_email.setText(p.getEmail());
			delegado.chb_favorito.setSelected(p.isFavorito());
			delegado.cmb_categoria.setSelectedItem(p.getCategoria());
			categoria = p.getCategoria();
			favorito = p.isFavorito();
		}
	}

	@Override
	public void itemStateChanged(ItemEvent e) {
		if (e.getStateChange() != ItemEvent.SELECTED)
			return;

		if (e.getSource() == delegado.cmb_categoria) {
			categoria = delegado.cmb_categoria.getSelectedItem().toString();
		} else if (e.getSource() == delegado.chb_favorito) {
			favorito = delegado.chb_favorito.isSelected();
		} else if (e.getSource() == delegado.cmb_idioma) {
			String lang = "es";
			if (delegado.cmb_idioma.getSelectedIndex() == 1)
				lang = "en";
			else if (delegado.cmb_idioma.getSelectedIndex() == 2)
				lang = "fr";
			delegado.cambiarIdioma(lang);
		}
	}
}