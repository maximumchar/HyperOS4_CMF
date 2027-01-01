/// Pure-Rust replacement for `sed -i "s|<bool name=\"KEY\">[^<]*</bool>|<bool name=\"KEY\">BOOL</bool>|g"`.
/// Returns `(patched_xml, replacements_made)`.
pub fn patch_bool_tag(input: &str, key: &str, value: bool) -> (String, usize) {
    let needle = format!("<bool name=\"{key}\">");
    let end_tag = "</bool>";
    let replacement = if value { "true" } else { "false" };

    let mut out = String::with_capacity(input.len() + 16);
    let mut cursor = 0;
    let mut count = 0;

    while let Some(rel_start) = input[cursor..].find(&needle) {
        let start = cursor + rel_start;
        let val_start = start + needle.len();
        if let Some(rel_end) = input[val_start..].find(end_tag) {
            let val_end = val_start + rel_end;
            // Match `[^<]*` semantics so malformed nested tags are skipped safely.
            if !input[val_start..val_end].contains('<') {
                out.push_str(&input[cursor..val_start]);
                out.push_str(replacement);
                out.push_str(end_tag);
                cursor = val_end + end_tag.len();
                count += 1;
                continue;
            }
        }
        out.push_str(&input[cursor..val_start]);
        cursor = val_start;
    }

    out.push_str(&input[cursor..]);
    (out, count)
}

pub fn apply_bool_patches(input: &str, patches: &[(&str, bool)]) -> (String, usize) {
    let mut current = input.to_string();
    let mut total = 0;
    for &(key, val) in patches {
        let (next, n) = patch_bool_tag(&current, key, val);
        current = next;
        total += n;
    }
    (current, total)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn patches_matching_bool_tags_only() {
        let xml = r#"<features>
    <bool name="support_hdr_enhance">true</bool>
    <bool name="is_aod_need_grayscale">false</bool>
    <bool name="support_hdr_enhance_extra">true</bool>
</features>"#;
        let (out, n) = apply_bool_patches(
            xml,
            &[
                ("support_hdr_enhance", false),
                ("is_aod_need_grayscale", true),
            ],
        );
        assert_eq!(n, 2);
        assert!(out.contains(r#"<bool name="support_hdr_enhance">false</bool>"#));
        assert!(out.contains(r#"<bool name="is_aod_need_grayscale">true</bool>"#));
        assert!(out.contains(r#"<bool name="support_hdr_enhance_extra">true</bool>"#));
    }

    #[test]
    fn skips_malformed_inner_lt() {
        let xml = r#"<bool name="foo">bar<baz</bool><bool name="foo">true</bool>"#;
        let (out, n) = patch_bool_tag(xml, "foo", false);
        assert_eq!(n, 1);
        assert_eq!(
            out,
            r#"<bool name="foo">bar<baz</bool><bool name="foo">false</bool>"#
        );
    }

    #[test]
    fn patches_multiple_occurrences() {
        let xml = r#"<bool name="x">true</bool> <bool name="x">false</bool>"#;
        let (out, n) = patch_bool_tag(xml, "x", true);
        assert_eq!(n, 2);
        assert_eq!(out, r#"<bool name="x">true</bool> <bool name="x">true</bool>"#);
    }
}
