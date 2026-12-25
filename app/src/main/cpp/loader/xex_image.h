// A imagem PE desencriptada e descomprimida de um default.xex (XEX2), sem o runtime: o mesmo código no aparelho
// (libmain.so, JNI do import) e no PC (tools/xex-image, build de release). A chave do libgame.so é o SHA-256 dela.
#pragma once

#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

namespace dragonburst {

struct XexImage {
  std::vector<uint8_t> pe;  // a imagem (security_info.image_size bytes)
  uint32_t title_id = 0;    // do cabeçalho de execução (0 se não houver)
  std::string error;        // vazio = ok
};

// Lê o XEX da memória. Só a chave retail (é o disco do jogador).
XexImage ReadXexImage(const uint8_t* xex, size_t size);

// Extrai o bloco XDBF (tabela de conquistas, textos e ícones PNG) do recurso do título no XEX2.
std::vector<uint8_t> ExtractXexXdbf(const uint8_t* xex, size_t size, uint32_t* title_id_out = nullptr);

}  // namespace dragonburst
