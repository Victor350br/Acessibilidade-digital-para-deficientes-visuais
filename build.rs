// Embute o icone e as informacoes de versao no executavel do Windows.
fn main() {
    if std::env::var("CARGO_CFG_TARGET_OS").as_deref() == Ok("windows") {
        let mut res = winresource::WindowsResource::new();
        res.set_icon("assets/icone.ico");
        res.set("ProductName", "Sonar Mouse");
        res.set("FileDescription", "Sonar Mouse - localizador sonoro de elementos clicaveis");
        res.set("LegalCopyright", "Projeto academico - Acessibilidade digital para deficientes visuais");
        res.compile().expect("falha ao embutir o icone");
    }
}
