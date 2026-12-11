# intention: "TfDuplicatedOutput"
# fix: "Rename block"
# position: 0: "output "a" {"
#
output "a1" {
  value = "x"
}
output "b" {
  value = ""
}
output "c" {
  value = ""
}
