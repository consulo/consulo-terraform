# intention: "TfDuplicatedVariable"
# fix: "Rename block"
# position: 0: "variable "x" {"
#
variable "x1" {
}
variable "y" {
  default = "1"
}
variable "z" {
}
