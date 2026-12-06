package com.example.huertasaludable.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import com.example.huertasaludable.api.cultivo.Cultivo;
import com.example.huertasaludable.api.cultivo.CultivoRepository;
import com.example.huertasaludable.api.sector.Sector;
import com.example.huertasaludable.api.sector.SectorRepository;
import com.example.huertasaludable.api.usuario.Rol;
import com.example.huertasaludable.api.usuario.Usuario;
import com.example.huertasaludable.api.usuario.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class DemoDataBootstrapTest {

	@Mock
	private SectorRepository sectores;
	@Mock
	private CultivoRepository cultivos;
	@Mock
	private UsuarioRepository usuarios;
	@Mock
	private PasswordEncoder passwordEncoder;
	@Captor
	private ArgumentCaptor<List<Sector>> sectoresGuardados;
	@Captor
	private ArgumentCaptor<List<Cultivo>> cultivosGuardados;
	@Captor
	private ArgumentCaptor<Usuario> usuarioGuardado;

	@Test
	void creaMuestrasRelacionadasCuandoLaBaseEstaVacia() {
		when(sectores.count()).thenReturn(0L);
		when(cultivos.count()).thenReturn(0L);
		when(sectores.saveAll(anyList())).thenAnswer(invocacion -> invocacion.getArgument(0));
		DemoDataBootstrap bootstrap = crearBootstrap(true, false, "", "", "", "");

		bootstrap.run(null);

		verify(sectores).saveAll(sectoresGuardados.capture());
		verify(cultivos).saveAll(cultivosGuardados.capture());
		assertEquals(3, sectoresGuardados.getValue().size());
		assertEquals(4, cultivosGuardados.getValue().size());
		assertSame(sectoresGuardados.getValue().get(0), cultivosGuardados.getValue().get(0).getSector());
		assertSame(sectoresGuardados.getValue().get(1), cultivosGuardados.getValue().get(3).getSector());
	}

	@Test
	void noAgregaMuestrasSiYaHaySectores() {
		when(sectores.count()).thenReturn(1L);
		DemoDataBootstrap bootstrap = crearBootstrap(true, false, "", "", "", "");

		bootstrap.run(null);

		verify(sectores, never()).saveAll(anyList());
		verify(cultivos, never()).saveAll(anyList());
	}

	@Test
	void puedeDeshabilitarLaCargaDeMuestras() {
		DemoDataBootstrap bootstrap = crearBootstrap(false, false, "", "", "", "");

		bootstrap.run(null);

		verify(sectores, never()).count();
		verify(cultivos, never()).count();
		verifyNoInteractions(usuarios, passwordEncoder);
	}

	@Test
	void creaColaboradorConDatosConfiguradosYPasswordCodificada() {
		String email = "colaborador@huerta.cl";
		String password = "Contrasena-segura-123";
		when(usuarios.existsByEmailIgnoreCase(email)).thenReturn(false);
		when(passwordEncoder.encode(password)).thenReturn("bcrypt-hash");
		DemoDataBootstrap bootstrap = crearBootstrap(false, true, " Colaborador Demo ", " Colaborador@Huerta.cl ",
				" Taller de huerta ", password);

		bootstrap.run(null);

		verify(usuarios).save(usuarioGuardado.capture());
		Usuario usuario = usuarioGuardado.getValue();
		assertEquals("Colaborador Demo", usuario.getNombre());
		assertEquals(email, usuario.getEmail());
		assertEquals("bcrypt-hash", usuario.getPassword());
		assertEquals(Rol.COLABORADOR, usuario.getRol());
		assertEquals("Taller de huerta", usuario.getTallerGrupo());
		assertTrue(usuario.isActivo());
		verify(passwordEncoder).encode(password);
		verify(sectores, never()).count();
		verify(cultivos, never()).count();
	}

	@Test
	void noSobrescribeColaboradorConCorreoExistente() {
		when(usuarios.existsByEmailIgnoreCase("colaborador@huerta.cl")).thenReturn(true);
		DemoDataBootstrap bootstrap = crearBootstrap(false, true, "Colaborador Demo", "COLABORADOR@HUERTA.CL",
				"Taller de huerta", "Contrasena-segura-123");

		bootstrap.run(null);

		verify(usuarios).existsByEmailIgnoreCase("colaborador@huerta.cl");
		verify(usuarios, never()).save(any(Usuario.class));
		verifyNoInteractions(passwordEncoder);
	}

	@Test
	void creaColaboradorAunqueYaExistanCultivos() {
		when(sectores.count()).thenReturn(0L);
		when(cultivos.count()).thenReturn(1L);
		when(usuarios.existsByEmailIgnoreCase("colaborador@huerta.cl")).thenReturn(false);
		when(passwordEncoder.encode("Contrasena-segura-123")).thenReturn("bcrypt-hash");
		DemoDataBootstrap bootstrap = crearBootstrap(true, true, "Colaborador Demo", "colaborador@huerta.cl",
				"Taller de huerta", "Contrasena-segura-123");

		bootstrap.run(null);

		verify(sectores, never()).saveAll(anyList());
		verify(cultivos, never()).saveAll(anyList());
		verify(usuarios).save(any(Usuario.class));
	}

	@Test
	void exigeConfiguracionCuandoLaCargaDeUsuariosEstaHabilitada() {
		DemoDataBootstrap bootstrap = crearBootstrap(false, true, "", "", "", "");

		assertThrows(IllegalStateException.class, () -> bootstrap.run(null));

		verifyNoInteractions(usuarios, passwordEncoder);
	}

	@Test
	void rechazaPasswordCompuestaSoloPorEspacios() {
		DemoDataBootstrap bootstrap = crearBootstrap(false, true, "Colaborador Demo", "colaborador@huerta.cl",
				"Taller de huerta", "            ");

		assertThrows(IllegalStateException.class, () -> bootstrap.run(null));

		verifyNoInteractions(usuarios, passwordEncoder);
	}

	private DemoDataBootstrap crearBootstrap(
			boolean datosDemoHabilitados,
			boolean usuariosDemoHabilitados,
			String nombre,
			String email,
			String tallerGrupo,
			String password) {
		return new DemoDataBootstrap(sectores, cultivos, usuarios, passwordEncoder, datosDemoHabilitados,
				usuariosDemoHabilitados, nombre, email, tallerGrupo, password);
	}
}