# Terraform and HCL support for Consulo

HCL (`.hcl`, `.nomad`), Terraform and OpenTofu configuration files (`.tf`, `.tfvars`, `.tofu`), HIL interpolations
(`${...}`, `%{...}`), Terragrunt (`terragrunt.hcl`), Terraform stacks (`.tfcomponent.hcl`, `.tfdeploy.hcl`), Terraform test
files (`.tftest.hcl`, `.tfmock.hcl`) and Terraform templates (`.tftpl` with a template data language): lexers and parsers,
highlighting and color settings, completion, references, find usages, rename, introduce variable, inspections and quick fixes,
documentation for the bundled model, formatter and code style settings, folding, structure view, run configurations
(init/validate/plan/apply/destroy) and tool settings, copyright updating.

The Terraform model comes from the bundled data (functions, backends, provisioners) and from provider schemas that the local
`terraform`/`tofu` CLI writes for a project with a lock file (`terraform providers schema -json`). Provider metadata from the
Terraform Registry, remote documentation and the tool installer are not available.

Modules: `terraform-impl` (all code), `plugin` (packaging), `it` (headless integration tests on consulo-it).
