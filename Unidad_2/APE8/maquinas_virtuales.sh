#!/usr/bin/env bash
# Crea y maneja las dos maquinas virtuales de la APE 8 (PC2 y PC3) en Linux Mint o Ubuntu.
#
#   ./maquinas_virtuales.sh crear       instala KVM, crea PC2 y PC3 y les copia el codigo
#   ./maquinas_virtuales.sh encender    las vuelve a encender otro dia
#   ./maquinas_virtuales.sh entrar 2    abre la terminal de la PC2 (o 3)
#   ./maquinas_virtuales.sh copiar      vuelve a copiar la carpeta codigo si la cambias
#   ./maquinas_virtuales.sh traer 3 archivo.pcap    trae un archivo de la PC3 a capturas/
#   ./maquinas_virtuales.sh apagar
#   ./maquinas_virtuales.sh borrar      elimina las dos maquinas (pide confirmacion)
#
# PC1 (tu computadora) = 192.168.122.1    PC2 = 192.168.122.11    PC3 = 192.168.122.12
# Usuario de las maquinas: ubuntu    Clave (solo en su pantalla): ape8
set -e
cd "$(dirname "$0")"
DISCOS=/var/lib/libvirt/images
WEB=https://cloud-images.ubuntu.com/noble/current
IMAGEN=noble-server-cloudimg-amd64.img
BASE=$DISCOS/ape8_base.img
LLAVE=$HOME/.ssh/ape8_vm
SSH=(-i "$LLAVE" -o StrictHostKeyChecking=accept-new -o UserKnownHostsFile="$HOME/.ssh/ape8_conocidos" -o ConnectTimeout=5)

ip_de() { case "$1" in 2) echo 192.168.122.11;; 3) echo 192.168.122.12;; *) echo "Escribe 2 o 3" >&2; exit 1;; esac; }
virsh_() { sudo virsh -q -c qemu:///system "$@"; }
existe() { virsh_ dominfo "$1" >/dev/null 2>&1; }

esperar() {
  for n in 2 3; do
    printf 'Esperando a que inicie la PC%s ' "$n"
    for _ in $(seq 60); do
      if ssh "${SSH[@]}" -o BatchMode=yes "ubuntu@$(ip_de $n)" true 2>/dev/null; then echo " lista"; continue 2; fi
      printf .; sleep 5
    done
    echo; echo "La PC$n no respondio en 5 minutos. Abre virt-manager para ver su pantalla."; exit 1
  done
}

copiar() {
  for n in 2 3; do
    tar cz --exclude=__pycache__ --exclude=resultados codigo | ssh "${SSH[@]}" "ubuntu@$(ip_de $n)" 'tar xz'
    echo "Codigo copiado en la PC$n"
  done
}

crear() {
  [ -f codigo/nodo.py ] || { echo "Este script debe estar junto a la carpeta codigo."; exit 1; }
  if ! grep -qE 'vmx|svm' /proc/cpuinfo; then
    echo "La virtualizacion esta desactivada. Activala en la BIOS (Intel VT-x o AMD-V / SVM) y vuelve a ejecutar."; exit 1
  fi
  echo "1/5 Instalando KVM y virt-manager"
  sudo apt-get update -q
  sudo apt-get install -y -q virt-manager virtinst libvirt-daemon-system libvirt-clients qemu-system-x86 qemu-utils genisoimage tcpdump wget openssh-client
  sudo systemctl enable --now libvirtd

  echo "2/5 Preparando la red"
  virsh_ net-info default >/dev/null 2>&1 || virsh_ net-define /usr/share/libvirt/networks/default.xml
  virsh_ net-info default | grep -qE '(Activ[eo]|Activar):? +(yes|s)' || virsh_ net-start default 2>/dev/null || true
  virsh_ net-autostart default
  for n in 2 3; do
    virsh_ net-dumpxml default | grep -q "$(ip_de $n)'" || virsh_ net-update default add ip-dhcp-host \
      "<host mac='52:54:00:08:00:0$n' name='pc$n' ip='$(ip_de $n)'/>" --live --config
  done
  if sudo ufw status 2>/dev/null | grep -qE 'Status: active|Estado: activo'; then sudo ufw allow in on virbr0; fi

  echo "3/5 Descargando Ubuntu 24.04 (unos 600 MB, solo la primera vez)"
  if ! sudo test -f $BASE; then
    tmp=$(mktemp -d)
    wget -q --show-progress -O "$tmp/$IMAGEN" "$WEB/$IMAGEN"
    wget -q -O - "$WEB/SHA256SUMS" | grep "$IMAGEN\$" | (cd "$tmp" && sha256sum -c -) || { echo "La descarga llego danada. Ejecuta de nuevo."; exit 1; }
    sudo mv "$tmp/$IMAGEN" $BASE; rmdir "$tmp"
  fi

  echo "4/5 Creando las maquinas"
  mkdir -p "$HOME/.ssh"; chmod 700 "$HOME/.ssh"
  [ -f "$LLAVE" ] || ssh-keygen -q -t ed25519 -N '' -C ape8 -f "$LLAVE"
  for n in 2 3; do
    if existe pc$n; then echo "La PC$n ya existe"; virsh_ start pc$n 2>/dev/null || true; continue; fi
    conf=/tmp/ape8_pc$n.yaml
    cat > "$conf" <<FIN
#cloud-config
hostname: pc$n
timezone: America/Guayaquil
password: ape8
chpasswd: {expire: false}
ssh_pwauth: false
ssh_authorized_keys:
  - $(cat "$LLAVE.pub")
package_update: true
packages: [tcpdump]
FIN
    sudo qemu-img create -q -f qcow2 -F qcow2 -b $BASE $DISCOS/ape8_pc$n.qcow2 10G
    sudo virt-install -q --connect qemu:///system --name pc$n --memory 1024 --vcpus 1 --import \
      --osinfo detect=on,require=off --disk path=$DISCOS/ape8_pc$n.qcow2,bus=virtio \
      --network network=default,mac=52:54:00:08:00:0$n,model=virtio \
      --graphics vnc --noautoconsole --cloud-init user-data="$conf"
  done

  echo "5/5 Copiando el codigo"
  printf '{\n  "1": "192.168.122.1",\n  "2": "192.168.122.11",\n  "3": "192.168.122.12"\n}\n' > codigo/red.json
  esperar
  copiar
  cat <<'FIN'

LISTO. Abre tres terminales en esta carpeta:
  1)  cd codigo && python3 nodo.py --id 1
  2)  ./maquinas_virtuales.sh entrar 2      y dentro:  cd codigo && python3 nodo.py --id 2
  3)  ./maquinas_virtuales.sh entrar 3      y dentro:  cd codigo && python3 nodo.py --id 3
Panel: http://localhost:8501
FIN
}

case "${1:-}" in
  crear) crear ;;
  encender) for n in 2 3; do virsh_ start pc$n 2>/dev/null || true; done; esperar ;;
  apagar) for n in 2 3; do virsh_ shutdown pc$n || true; done ;;
  entrar) ip=$(ip_de "${2:-}"); exec ssh "${SSH[@]}" "ubuntu@$ip" ;;
  copiar) copiar ;;
  traer) ip=$(ip_de "${2:-}"); mkdir -p capturas; scp "${SSH[@]}" "ubuntu@$ip:${3:?Escribe el nombre del archivo}" capturas/ ;;
  borrar)
    read -r -p "Se borraran la PC2 y la PC3 con todo su contenido. Escribe SI para continuar: " r
    [ "$r" = SI ] || exit 1
    for n in 2 3; do
      virsh_ destroy pc$n 2>/dev/null || true; virsh_ undefine pc$n 2>/dev/null || true
    done
    sudo rm -f /var/lib/libvirt/images/ape8_pc2.qcow2 /var/lib/libvirt/images/ape8_pc3.qcow2
    for n in 2 3; do ssh-keygen -q -f "$HOME/.ssh/ape8_conocidos" -R "$(ip_de $n)" 2>/dev/null || true; done ;;
  *) sed -n '2,14p' "$0" ;;
esac
