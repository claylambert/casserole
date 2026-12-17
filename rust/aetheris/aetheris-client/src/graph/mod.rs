//! The graph desk. One component draws one Java surface.
//! The model takes no painter. The layouts take no egui context.

pub mod desk;
pub mod divider;
pub mod inspector;
pub mod layout;
pub mod mark;
pub mod model;
pub mod notice;
pub mod palette;
pub mod picture;
pub mod sink;
pub mod store;
pub mod strip;
pub mod walk;

pub use desk::{GraphDesk, GraphShelf};
pub use model::GraphModel;
pub use notice::{GraphNotice, NoticeMark};
pub use store::apply_schema;
